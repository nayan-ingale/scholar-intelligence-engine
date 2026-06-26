package com.leap.sie.llm;

import com.leap.sie.dto.engine.DecisionContext;
import com.leap.sie.dto.engine.DeterministicDecision;
import com.leap.sie.dto.llm.AdvisorTurnResult;
import com.leap.sie.dto.llm.AiBrief;
import com.leap.sie.dto.llm.DecisionReasoning;
import com.leap.sie.entity.ChatMessage;
import com.leap.sie.entity.StudentInsight;
import com.leap.sie.entity.University;

import java.util.List;

/**
 * The single AI choke point (LLD §13) — provider-agnostic. Three live tasks, all over Leap's
 * internal OpenAI-compatible AI Gateway (chat completions), structured JSON output, prompts loaded
 * from {@code resources/prompts/}, and every call logged to {@code LlmInteraction}. Live only —
 * never mocked. The transport (WebClient + ChatCompletion DTOs) lives in {@link AiGatewayService};
 * no provider name appears in this business-layer interface.
 */
public interface AiGateway {

    /**
     * One structured advisor turn → reply + control + extracted conversation signals.
     * The system prompt is a study-abroad advisor that refuses off-domain questions and
     * recommends a counsellor only naturally (confidence-aware).
     *
     * @param shortlistedCourses human-readable labels for courses the student shortlisted/liked
     *                           (e.g. "MS Computer Science @ University of Toronto, Canada")
     */
    AdvisorTurnResult advisorTurn(List<ChatMessage> history, StudentInsight insight,
                                  List<University> context, List<String> shortlistedCourses,
                                  String userText);

    /** Decision reasoning over the engine's deterministic output (honesty-guardrailed). */
    DecisionReasoning decisionReasoning(DecisionContext ctx, DeterministicDecision det);

    /** The counsellor AI Brief — "understand this student in under 2 minutes". */
    AiBrief aiBriefPreparation(MeetingContext ctx);

    /** True when the gateway is configured (base URL + API key) — lets callers skip gracefully. */
    boolean isAvailable();
}
