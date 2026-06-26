package com.leap.sdi.dto.response;

import com.leap.sdi.common.enums.ReadinessBand;
import com.leap.sdi.dto.engine.SignalContribution;
import com.leap.sdi.dto.llm.DecisionReasoning;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/**
 * Full decision payload (LLD §9): the deterministic engine block (readiness/band/contributions)
 * plus the nested Claude {@code reasoning} block ({@link DecisionReasoning}). The 0–100
 * {@code readiness} is ALWAYS the engine's; {@code reasoning} carries the Claude narrative
 * (blocker/owner/channel/talking-points/NBA…). {@code computedAt} is the snapshot timestamp.
 */
public record DecisionResponse(
        String studentId,
        LocalDate forDate,
        int readiness,
        ReadinessBand band,
        List<SignalContribution> contributions,
        DecisionReasoning reasoning,
        Instant computedAt
) {
}
