package com.leap.sie.controller;

import com.leap.sie.config.AiGatewayConfig.AiGatewayProperties;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.reactive.function.client.WebClient;

import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * AI Gateway health probe (LLD §13). Served at {@code GET /api/ai/health} (context-path is
 * {@code /api}); permitted unauthenticated in {@code SecurityConfig}. Does a tiny live chat
 * completion and reports {@code {status, model, baseHost, latencyMs, error?}}.
 *
 * <p>Never returns or logs the API key — only the host (not the full base URL) is exposed.
 */
@RestController
@RequestMapping("/ai")
public class AiHealthController {

    private final WebClient webClient;
    private final AiGatewayProperties props;

    public AiHealthController(WebClient aiGatewayWebClient, AiGatewayProperties aiGatewayProperties) {
        this.webClient = aiGatewayWebClient;
        this.props = aiGatewayProperties;
    }

    @GetMapping("/health")
    public Map<String, Object> health() {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("model", props.getModel());
        out.put("baseHost", props.baseHost());

        boolean configured = props.getBaseUrl() != null && !props.getBaseUrl().isBlank()
                && props.getApiKey() != null && !props.getApiKey().isBlank();
        if (!configured) {
            out.put("status", "DOWN");
            out.put("latencyMs", 0L);
            out.put("error", "AI Gateway not configured (AI_BASE_URL + AI_API_KEY)");
            return out;
        }

        long start = System.currentTimeMillis();
        try {
            Map<String, Object> body = new LinkedHashMap<>();
            body.put("model", props.getModel());
            body.put("messages", List.of(Map.of("role", "user", "content", "ping")));
            body.put("temperature", 0);
            body.put("max_tokens", 1);
            if (props.isJsonMode()) {
                // Keep the probe shape identical to real calls; ask for a trivial JSON object.
                body.put("response_format", Map.of("type", "json_object"));
                body.put("messages", List.of(Map.of("role", "user",
                        "content", "Return ONLY {\"ok\":true}")));
            }

            webClient.post()
                    .uri("/chat/completions")
                    .bodyValue(body)
                    .retrieve()
                    .toBodilessEntity()
                    .block(Duration.ofSeconds(Math.min(10, Math.max(1, props.getTimeoutSeconds()))));

            out.put("status", "UP");
            out.put("latencyMs", System.currentTimeMillis() - start);
            return out;
        } catch (RuntimeException e) {
            out.put("status", "DOWN");
            out.put("latencyMs", System.currentTimeMillis() - start);
            // Surface the failure reason WITHOUT the key (the key is never part of the message).
            out.put("error", e.getMessage());
            return out;
        }
    }
}
