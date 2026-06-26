package com.leap.sie.llm;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.fasterxml.jackson.module.paramnames.ParameterNamesModule;
import com.leap.sie.config.AiGatewayConfig.AiGatewayProperties;
import com.leap.sie.common.ApiException;
import com.leap.sie.dto.engine.DecisionContext;
import com.leap.sie.dto.engine.DeterministicDecision;
import com.leap.sie.dto.llm.AdvisorTurnResult;
import com.leap.sie.dto.llm.AiBrief;
import com.leap.sie.dto.llm.DecisionReasoning;
import com.leap.sie.entity.ChatMessage;
import com.leap.sie.entity.LlmInteraction;
import com.leap.sie.entity.StudentInsight;
import com.leap.sie.entity.University;
import com.leap.sie.repository.LlmInteractionRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import reactor.core.publisher.Mono;
import reactor.util.retry.Retry;

import java.io.IOException;
import java.lang.reflect.RecordComponent;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.StringJoiner;

/**
 * The live AI Gateway (LLD §13) — provider-agnostic OpenAI-compatible transport (Qwen/vLLM today).
 * Swaps ONLY the transport vs the prior SDK gateway: every feature, the three ops, the external
 * prompts ({@link PromptBuilder}), the DTOs, and the {@code LlmInteraction} logging are preserved.
 *
 * <p>Each op builds the same {@code messages} array — {@code [{system}, ...history (USER/ASSISTANT),
 * {user payload}]} — sends {@code response_format:json_object} + {@code temperature:0} +
 * {@code max_tokens}, runs the response through {@link ResponseNormalizer} (so chain-of-thought
 * leaks never reach the parser), Jackson-parses the clean JSON into the EXISTING record, and logs
 * the call. A concise "Return ONLY a JSON object with these keys: …" hint, derived at the transport
 * layer from the target record, is appended to the system message (the external prompt FILES are
 * untouched, and the prior SDK injected the schema out-of-band).
 *
 * <p><b>No-config path:</b> {@link #isAvailable()} is false when base URL or API key is unset;
 * callers SKIP the live call with a logged warning. Reasoning is never mocked here.
 */
@Component
public class AiGatewayService implements AiGateway {

    private static final Logger log = LoggerFactory.getLogger(AiGatewayService.class);

    private final WebClient webClient;
    private final AiGatewayProperties props;
    private final PromptBuilder prompts;
    private final ResponseNormalizer normalizer;
    private final LlmInteractionRepository interactions;

    /**
     * Dedicated mapper: tolerate unknown keys + omit nulls. Modules are registered explicitly so
     * record components bind by name (parameter-names) and java.time fields parse, independent of
     * any auto-configured Spring mapper.
     */
    private final ObjectMapper json = new ObjectMapper()
            .registerModule(new ParameterNamesModule())
            .registerModule(new JavaTimeModule())
            .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false)
            .setSerializationInclusion(JsonInclude.Include.NON_NULL);

    public AiGatewayService(WebClient aiGatewayWebClient, AiGatewayProperties aiGatewayProperties,
                            PromptBuilder prompts, ResponseNormalizer normalizer,
                            LlmInteractionRepository interactions) {
        this.webClient = aiGatewayWebClient;
        this.props = aiGatewayProperties;
        this.prompts = prompts;
        this.normalizer = normalizer;
        this.interactions = interactions;
    }

    @Override
    public boolean isAvailable() {
        return props.getBaseUrl() != null && !props.getBaseUrl().isBlank()
                && props.getApiKey() != null && !props.getApiKey().isBlank();
    }

    @Override
    public AdvisorTurnResult advisorTurn(List<ChatMessage> history, StudentInsight insight,
                                         List<University> context, List<String> shortlistedCourses,
                                         String userText) {
        String userPayload = prompts.advisorUserPayload(insight, context, shortlistedCourses, history, userText);
        return call("advisorTurn", studentIdOf(insight),
                AdvisorTurnResult.class, prompts.advisorSystem(), history, userPayload);
    }

    @Override
    public DecisionReasoning decisionReasoning(DecisionContext ctx, DeterministicDecision det) {
        String userPayload = prompts.decisionUserPayload(ctx, det);
        return call("decisionReasoning", ctx.studentId(), DecisionReasoning.class,
                prompts.decisionSystem(), List.of(), userPayload);
    }

    @Override
    public AiBrief aiBriefPreparation(MeetingContext ctx) {
        String userPayload = prompts.aiBriefUserPayload(ctx);
        return call("aiBriefPreparation",
                ctx.student() != null ? ctx.student().getId() : null,
                AiBrief.class, prompts.aiBriefSystem(), List.of(), userPayload);
    }

    /** Best-effort studentId for logging — the insight may be detached (lazy student). */
    private static String studentIdOf(StudentInsight insight) {
        if (insight == null) {
            return null;
        }
        try {
            return insight.getStudent() != null ? insight.getStudent().getId() : null;
        } catch (RuntimeException lazyInit) {
            return null;
        }
    }

    /**
     * The single chat-completion template: assemble messages, POST {@code /chat/completions},
     * normalize, parse into the record, log the interaction. Identical contract to the prior SDK
     * gateway — only the transport differs.
     */
    private <T> T call(String task, String studentId, Class<T> outputType, String systemPrompt,
                       List<ChatMessage> history, String userPayload) {
        if (!isAvailable()) {
            // Never fabricate reasoning. Callers must gate on isAvailable(); this is the safety net.
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE,
                    "AI Gateway not configured (AI_BASE_URL + AI_API_KEY) — live (" + task + ") cannot run.");
        }

        // System message = the external (frozen) prompt + a transport-layer keys hint derived from
        // the target record. The prompt FILES are never edited; this hint lives only here.
        String systemMessage = systemPrompt + "\n\n" + keysHint(outputType);

        List<Map<String, String>> messages = new ArrayList<>();
        messages.add(message("system", systemMessage));
        for (ChatMessage m : history) {
            String content = m.getContent() == null ? "" : m.getContent();
            String role = "ASSISTANT".equalsIgnoreCase(m.getRole()) ? "assistant" : "user";
            messages.add(message(role, content));
        }
        messages.add(message("user", userPayload));

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("model", props.getModel());
        body.put("messages", messages);
        body.put("temperature", props.getTemperature());
        body.put("max_tokens", props.getMaxTokens());
        if (props.isJsonMode()) {
            body.put("response_format", Map.of("type", "json_object"));
        }
        if (props.isDisableReasoning()) {
            // Qwen/vLLM lever to suppress reasoning entirely (default OFF — json_object is enough).
            body.put("chat_template_kwargs", Map.of("enable_thinking", false));
        }

        String requestJson = writeQuietly(body);
        long start = System.currentTimeMillis();
        Duration timeout = Duration.ofSeconds(props.getTimeoutSeconds() > 0 ? props.getTimeoutSeconds() : 60);

        try {
            ChatCompletion completion = webClient.post()
                    .uri("/chat/completions")
                    .bodyValue(body)
                    .retrieve()
                    .bodyToMono(ChatCompletion.class)
                    .retryWhen(Retry.backoff(Math.max(0, props.getMaxRetries()), Duration.ofMillis(500))
                            .filter(AiGatewayService::isRetryable))
                    .block(timeout);

            long latency = System.currentTimeMillis() - start;

            if (completion == null || completion.choices == null || completion.choices.isEmpty()) {
                logInteraction(task, studentId, requestJson, null, null, null, latency, false,
                        "empty completion (no choices)");
                throw new ApiException(HttpStatus.BAD_GATEWAY,
                        "AI Gateway " + task + " returned no choices.");
            }

            ChatCompletion.Choice choice = completion.choices.get(0);
            String rawContent = choice.message != null ? choice.message.content : null;
            String finishReason = choice.finishReason;
            Integer promptTokens = completion.usage != null ? completion.usage.promptTokens : null;
            Integer completionTokens = completion.usage != null ? completion.usage.completionTokens : null;

            // Normalize BEFORE parsing — strip any reasoning leak / fences, extract the JSON object.
            String cleaned = normalizer.normalizeJson(rawContent);

            T parsed;
            try {
                parsed = json.readValue(cleaned, outputType);
            } catch (IOException parseErr) {
                logInteraction(task, studentId, requestJson, rawContent, promptTokens, completionTokens,
                        latency, false, "parse failure: " + parseErr.getMessage());
                throw new ApiException(HttpStatus.BAD_GATEWAY,
                        "AI Gateway " + task + " response did not parse into "
                                + outputType.getSimpleName() + ": " + parseErr.getMessage(), parseErr);
            }

            // Structured per-call log — op, model, latency, tokens, finish_reason, ok. NEVER the key.
            log.info("ai-gateway op={} model={} latencyMs={} promptTokens={} completionTokens={} "
                            + "finishReason={} ok=true",
                    task, props.getModel(), latency, promptTokens, completionTokens, finishReason);

            logInteraction(task, studentId, requestJson, String.valueOf(parsed),
                    promptTokens, completionTokens, latency, true, null);
            return parsed;
        } catch (ApiException e) {
            throw e;
        } catch (RuntimeException e) {
            long latency = System.currentTimeMillis() - start;
            log.warn("ai-gateway op={} model={} latencyMs={} ok=false err={}",
                    task, props.getModel(), latency, e.getMessage());
            logInteraction(task, studentId, requestJson, null, null, null, latency, false, e.getMessage());
            throw new ApiException(HttpStatus.BAD_GATEWAY,
                    "AI Gateway " + task + " call failed: " + e.getMessage(), e);
        }
    }

    private static Map<String, String> message(String role, String content) {
        Map<String, String> m = new LinkedHashMap<>();
        m.put("role", role);
        m.put("content", content);
        return m;
    }

    /**
     * Retry ONLY on timeout / IO / 5xx — never on 4xx (a 4xx is a request bug, not transient).
     * Covers reactor-netty read timeouts, connection drops, and server errors.
     */
    private static boolean isRetryable(Throwable t) {
        if (t instanceof WebClientResponseException wcre) {
            return wcre.getStatusCode().is5xxServerError();
        }
        // Timeouts + IO faults surface as IOException / reactor netty exceptions / timeout exceptions.
        for (Throwable c = t; c != null; c = c.getCause()) {
            if (c instanceof IOException
                    || c instanceof java.util.concurrent.TimeoutException
                    || c.getClass().getName().contains("io.netty.handler.timeout")
                    || c.getClass().getName().contains("reactor.netty")) {
                return true;
            }
        }
        return false;
    }

    /**
     * Build the keys hint from the target record's components (recurses one level into nested
     * record components so the model knows the shape). Appended to the system message only.
     */
    private static String keysHint(Class<?> recordType) {
        return "Return ONLY a JSON object with these keys: " + topLevelKeys(recordType)
                + ". Output strictly valid JSON — no prose, no markdown, no code fences.";
    }

    private static String topLevelKeys(Class<?> recordType) {
        if (!recordType.isRecord()) {
            return "{}";
        }
        StringJoiner sj = new StringJoiner(", ", "{", "}");
        for (RecordComponent rc : recordType.getRecordComponents()) {
            Class<?> ct = rc.getType();
            if (ct.isRecord()) {
                sj.add(rc.getName() + ": " + topLevelKeys(ct));
            } else {
                sj.add(rc.getName());
            }
        }
        return sj.toString();
    }

    private String writeQuietly(Object o) {
        try {
            return json.writeValueAsString(o);
        } catch (com.fasterxml.jackson.core.JsonProcessingException e) {
            return String.valueOf(o);
        }
    }

    private void logInteraction(String task, String studentId, String request, String response,
                                Integer inputTokens, Integer outputTokens, long latencyMs,
                                boolean success, String error) {
        try {
            LlmInteraction li = new LlmInteraction();
            li.setStudentId(studentId);
            li.setTask(task);
            li.setModel(props.getModel());
            li.setRequest(request);
            li.setResponse(response);
            li.setInputTokens(inputTokens);
            li.setOutputTokens(outputTokens);
            li.setLatencyMs(latencyMs);
            li.setSuccess(success);
            li.setError(error);
            li.setAt(Instant.now());
            interactions.save(li);
        } catch (RuntimeException ex) {
            // Observability must never break the request path.
            log.warn("Failed to persist LlmInteraction for task {}: {}", task, ex.getMessage());
        }
    }

    // --- Internal transport DTOs (open-standard "ChatCompletion" shape; unknown fields ignored) ---

    @JsonIgnoreProperties(ignoreUnknown = true)
    static class ChatCompletion {
        public List<Choice> choices;
        public Usage usage;

        @JsonIgnoreProperties(ignoreUnknown = true)
        static class Choice {
            public Message message;
            @com.fasterxml.jackson.annotation.JsonProperty("finish_reason")
            public String finishReason;
        }

        @JsonIgnoreProperties(ignoreUnknown = true)
        static class Message {
            public String role;
            public String content;
        }

        @JsonIgnoreProperties(ignoreUnknown = true)
        static class Usage {
            @com.fasterxml.jackson.annotation.JsonProperty("prompt_tokens")
            public Integer promptTokens;
            @com.fasterxml.jackson.annotation.JsonProperty("completion_tokens")
            public Integer completionTokens;
            @com.fasterxml.jackson.annotation.JsonProperty("total_tokens")
            public Integer totalTokens;
        }
    }
}
