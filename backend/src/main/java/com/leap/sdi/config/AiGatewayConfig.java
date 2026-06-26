package com.leap.sdi.config;

import io.netty.channel.ChannelOption;
import io.netty.handler.timeout.ReadTimeoutHandler;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.reactive.ReactorClientHttpConnector;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.netty.http.client.HttpClient;

import java.time.Duration;
import java.util.concurrent.TimeUnit;

/**
 * Provider-agnostic AI Gateway configuration (LLD §13). Binds {@code ai.gateway.*} from the
 * environment and builds the {@link WebClient} the {@code AiGatewayService} POSTs to
 * ({@code {base-url}/chat/completions} with {@code Authorization: Bearer ${api-key}}). Connect
 * timeout ~5s and a per-request read timeout from {@code timeout-seconds}; reactor-netty handles
 * the transport, the service applies the request timeout + retry via Reactor.
 *
 * <p>No provider name appears here — the gateway is OpenAI-compatible (Qwen/vLLM today), addressed
 * purely by base URL + key + model.
 */
@Configuration
public class AiGatewayConfig {

    /** Bound from {@code ai.gateway.*} in application.yml (env-backed). */
    @Bean
    @ConfigurationProperties(prefix = "ai.gateway")
    public AiGatewayProperties aiGatewayProperties() {
        return new AiGatewayProperties();
    }

    /**
     * The transport client: base URL + Bearer auth + JSON + reactor-netty connect/read timeouts.
     * Large in-memory buffer so big structured responses are not truncated.
     */
    @Bean
    public WebClient aiGatewayWebClient(AiGatewayProperties props) {
        long readSeconds = props.getTimeoutSeconds() > 0 ? props.getTimeoutSeconds() : 60;
        HttpClient httpClient = HttpClient.create()
                .option(ChannelOption.CONNECT_TIMEOUT_MILLIS, 5_000)
                .responseTimeout(Duration.ofSeconds(readSeconds))
                .doOnConnected(conn ->
                        conn.addHandlerLast(new ReadTimeoutHandler(readSeconds, TimeUnit.SECONDS)));

        WebClient.Builder builder = WebClient.builder()
                .clientConnector(new ReactorClientHttpConnector(httpClient))
                .defaultHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                .defaultHeader(HttpHeaders.ACCEPT, MediaType.APPLICATION_JSON_VALUE)
                .codecs(c -> c.defaultCodecs().maxInMemorySize(8 * 1024 * 1024));

        if (props.getBaseUrl() != null && !props.getBaseUrl().isBlank()) {
            builder.baseUrl(props.getBaseUrl());
        }
        if (props.getApiKey() != null && !props.getApiKey().isBlank()) {
            // Bearer auth — the key is set once here and NEVER logged anywhere.
            builder.defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer " + props.getApiKey());
        }
        return builder.build();
    }

    /**
     * Strongly-typed {@code ai.gateway.*} config. Bound to the env via application.yml:
     * base-url / api-key / model / temperature / max-tokens / timeout-seconds / max-retries /
     * json-mode / disable-reasoning.
     */
    public static class AiGatewayProperties {
        /** {@code ${AI_BASE_URL}} — e.g. http://host:8080/v1 (service POSTs to {base}/chat/completions). */
        private String baseUrl;
        /** {@code ${AI_API_KEY}} — sent as a Bearer token. Never logged. */
        private String apiKey;
        /** {@code ${AI_MODEL}} — e.g. Qwen/Qwen3.6-35B-A3B. */
        private String model;
        /** Sampling temperature; 0 for deterministic structured output. */
        private double temperature = 0;
        /** Output token cap per call. */
        private int maxTokens = 4096;
        /** Per-request timeout (connect ~5s separately). */
        private int timeoutSeconds = 60;
        /** Small exponential-backoff retries on timeout/IO/5xx (NOT 4xx). */
        private int maxRetries = 2;
        /** When true, send {@code response_format:{"type":"json_object"}} (clean JSON). */
        private boolean jsonMode = true;
        /**
         * When true, add Qwen/vLLM {@code chat_template_kwargs:{"enable_thinking":false}} to the
         * request body. Default OFF — json_object already yields clean output; the normalizer is
         * the durable safety net.
         */
        private boolean disableReasoning = false;

        public String getBaseUrl() {
            return baseUrl;
        }

        public void setBaseUrl(String baseUrl) {
            this.baseUrl = baseUrl;
        }

        public String getApiKey() {
            return apiKey;
        }

        public void setApiKey(String apiKey) {
            this.apiKey = apiKey;
        }

        public String getModel() {
            return model;
        }

        public void setModel(String model) {
            this.model = model;
        }

        public double getTemperature() {
            return temperature;
        }

        public void setTemperature(double temperature) {
            this.temperature = temperature;
        }

        public int getMaxTokens() {
            return maxTokens;
        }

        public void setMaxTokens(int maxTokens) {
            this.maxTokens = maxTokens;
        }

        public int getTimeoutSeconds() {
            return timeoutSeconds;
        }

        public void setTimeoutSeconds(int timeoutSeconds) {
            this.timeoutSeconds = timeoutSeconds;
        }

        public int getMaxRetries() {
            return maxRetries;
        }

        public void setMaxRetries(int maxRetries) {
            this.maxRetries = maxRetries;
        }

        public boolean isJsonMode() {
            return jsonMode;
        }

        public void setJsonMode(boolean jsonMode) {
            this.jsonMode = jsonMode;
        }

        public boolean isDisableReasoning() {
            return disableReasoning;
        }

        public void setDisableReasoning(boolean disableReasoning) {
            this.disableReasoning = disableReasoning;
        }

        /** Host-only view of the base URL for the health endpoint (never the full URL or key). */
        public String baseHost() {
            if (baseUrl == null || baseUrl.isBlank()) {
                return null;
            }
            try {
                return java.net.URI.create(baseUrl).getHost();
            } catch (RuntimeException e) {
                return null;
            }
        }
    }
}
