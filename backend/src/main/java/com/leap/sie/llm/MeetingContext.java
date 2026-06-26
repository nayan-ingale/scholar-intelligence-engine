package com.leap.sie.llm;

import com.leap.sie.dto.engine.AlternativeUni;
import com.leap.sie.dto.engine.DeterministicDecision;
import com.leap.sie.dto.engine.ExpectationGap;
import com.leap.sie.dto.engine.ProductOpportunity;
import com.leap.sie.dto.llm.DecisionReasoning;
import com.leap.sie.dto.llm.StudentProfile;
import com.leap.sie.entity.ChatMessage;
import com.leap.sie.entity.Student;
import com.leap.sie.entity.StudentInsight;

import java.util.List;

/**
 * Assembled input for {@code AiGateway.aiBriefPreparation} (LLD §13). Bundles everything the
 * AI Brief task needs: the student, the live conversation transcript, the extracted insight,
 * and the latest decision (deterministic block + AI reasoning) so the brief is grounded.
 *
 * <p>DEMO-MODE intelligence extension (additive): also carries the DETERMINISTIC engine inputs the
 * brief should weave in — the extracted {@code profile}, the {@code expectationGap} (gap math),
 * the matched {@code opportunities}, and the counsellor-only {@code alternativeUniversities}. The
 * engine owns these; the AI writes the prose around them.
 */
public record MeetingContext(
        Student student,
        List<ChatMessage> history,
        StudentInsight insight,
        DeterministicDecision deterministic,
        DecisionReasoning reasoning,
        // --- DEMO-MODE intelligence extension (additive, engine-provided) ---
        StudentProfile profile,
        ExpectationGap expectationGap,
        List<ProductOpportunity> opportunities,
        List<AlternativeUni> alternativeUniversities
) {
}
