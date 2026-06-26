/**
 * AI gateway — provider-agnostic transport (LLD §13). One choke point, three tasks:
 * {@code advisorTurn} · {@code decisionReasoning} · {@code aiBriefPreparation} (AI Brief).
 * Talks to Leap's internal OpenAI-compatible AI Gateway (chat completions, Qwen/vLLM today) over
 * Spring {@code WebClient}; every call is logged to {@code LlmInteraction}.
 *
 * <p>Contains {@link com.leap.sdi.llm.AiGateway} (the neutral interface),
 * {@link com.leap.sdi.llm.AiGatewayService} (the WebClient transport),
 * {@link com.leap.sdi.llm.ResponseNormalizer} (strips any reasoning leak before parsing), and
 * {@link com.leap.sdi.llm.PromptBuilder} (loads the frozen external prompts). The WebClient bean +
 * {@code ai.gateway.*} config live in {@code config.AiGatewayConfig}. No provider name appears in
 * the business-layer types.
 */
package com.leap.sdi.llm;
