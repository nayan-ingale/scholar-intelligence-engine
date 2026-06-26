package com.leap.sie.dto.engine;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonPropertyDescription;
import com.leap.sie.common.enums.OpportunityType;

/**
 * A contextually-relevant Leap product recommendation produced by the {@code OpportunityEngine}
 * (DEMO-MODE intelligence extension). Deterministic — derived from the student's profile vs. the
 * shortlisted/target universities. Surfaced on the student "Learn with Leap" card
 * ({@code AdvisorTurnResponse} / {@code AdvisorSignalsDigest}) and listed in the counsellor AI Brief.
 *
 * @param type      which opportunity (drives the FE icon/treatment)
 * @param title     short headline, e.g. "Crack IELTS with Leap"
 * @param reason    one-line why-this-is-relevant, e.g. "Most of your shortlisted universities require an IELTS score."
 * @param productUrl deep link to the Leap product
 * @param relevance short relevance tag, e.g. "high" — purely for FE emphasis
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record ProductOpportunity(
        OpportunityType type,
        @JsonPropertyDescription("Short headline for the Learn-with-Leap card.")
        String title,
        @JsonPropertyDescription("One-line, contextual reason this is relevant to the student.")
        String reason,
        String productUrl,
        String relevance
) {
}
