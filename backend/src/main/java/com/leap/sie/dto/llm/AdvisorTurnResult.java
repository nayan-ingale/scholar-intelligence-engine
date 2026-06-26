package com.leap.sie.dto.llm;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonPropertyDescription;
import com.leap.sie.common.enums.AnswerConfidence;
import com.leap.sie.common.enums.RecommendationStrength;

/**
 * Student advisor — ONE structured call returns reply + control + extracted signals
 * (live "conversation → signals"). LLD §9/§13. Internal; the FE-facing slice is
 * {@code AdvisorTurnResponse}. Tolerant of unknown keys — the gateway model may emit extras.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record AdvisorTurnResult(
        @JsonPropertyDescription("Helpful, study-abroad-only reply. Politely refuse out-of-domain questions.")
        String reply,
        @JsonPropertyDescription("HIGH if answerable from available info; LOW if profile-specific / needs a human")
        AnswerConfidence answerConfidence,
        @JsonPropertyDescription("true only when a counsellor would genuinely help (LOW confidence or profile-specific)")
        boolean recommendCounsellor,
        @JsonPropertyDescription("NONE | SOFT (medium confidence) | STRONG (low/guarantee/which-should-I-choose)")
        RecommendationStrength recommendationStrength,
        ConversationSignals signals,
        @JsonPropertyDescription("The student's study-abroad profile built from the WHOLE conversation so far; "
                + "leave any unknown field null. DEMO-MODE intelligence extension.")
        StudentProfile profile
) {
}
