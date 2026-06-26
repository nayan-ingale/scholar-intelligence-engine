package com.leap.sie.dto.llm;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonPropertyDescription;
import com.leap.sie.common.enums.ConcernLevel;

/**
 * Conversation signals extracted from the chat every advisor turn (live AI output),
 * upserted into StudentInsight. Structured-output record (LLD §9). Tolerant of unknown keys.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record ConversationSignals(
        boolean scholarshipInterest,
        ConcernLevel financialConcern,
        ConcernLevel roiConcern,
        ConcernLevel visaConcern,
        ConcernLevel placementConcern,
        ConcernLevel countryConcern,
        ConcernLevel courseFitConcern,
        String countryPreference,
        String coursePreference,
        @JsonPropertyDescription("0-100")
        int trustLevel,
        @JsonPropertyDescription("0-100")
        int confidenceLevel,
        @JsonPropertyDescription("0-100")
        int engagementLevel,
        @JsonPropertyDescription("2-3 sentence rolling summary of the student's situation & goals")
        String conversationSummary
) {
}
