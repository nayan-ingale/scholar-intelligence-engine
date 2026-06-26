package com.leap.sdi.dto.llm;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonPropertyDescription;
import com.leap.sdi.common.enums.BlockerType;
import com.leap.sdi.common.enums.Channel;
import com.leap.sdi.common.enums.Owner;

import java.util.List;

/**
 * AI {@code decisionReasoning} output — the decision narrative/NBA/owner/channel within the
 * closed enums (LLD §9/§13). The 0–100 score is always the engine's, not this. Tolerant of
 * unknown keys — the gateway model may emit extras.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record DecisionReasoning(
        BlockerType primaryBlocker,
        String blockerEvidence,
        Owner recommendedOwner,
        Channel recommendedChannel,
        List<String> talkingPoints,
        String nextBestAction,
        String whatsappDraft,
        String expectedMilestone,
        String reasoning,
        @JsonPropertyDescription("0-100")
        int confidence
) {
}
