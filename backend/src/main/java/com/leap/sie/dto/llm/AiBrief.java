package com.leap.sie.dto.llm;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonPropertyDescription;
import com.leap.sie.dto.engine.AlternativeUni;
import com.leap.sie.dto.engine.ExpectationGap;
import com.leap.sie.dto.engine.ProductOpportunity;

import java.util.List;

/**
 * The counsellor briefing — AI {@code aiBriefPreparation} output. Renamed from the LLD's
 * {@code MeetingPrep} to {@code AiBrief} (CHANGELOG: "AI Brief" is the artifact name).
 * Persisted on the Decision row as {@code aiBrief} JSON.
 *
 * <p>DEMO-MODE intelligence extension (additive): the AI also composes a {@code studentSnapshot}
 * and is GIVEN the engine-computed {@code profile}, {@code expectationGap}, {@code opportunities},
 * and {@code alternativeUniversities} (deterministic inputs) to weave into the brief. The engine
 * owns the gap math / opportunity matching / alternatives / profile; the AI writes the prose.
 * The original fields are unchanged. Tolerant of unknown keys — the gateway model may emit extras.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record AiBrief(
        @JsonPropertyDescription("2-3 sentence summary so a counsellor understands this student in 2 minutes")
        String conversationSummary,
        List<String> studentGoals,
        List<String> mainConcerns,
        String behaviourSummary,
        @JsonPropertyDescription("Questions the student already asked the AI advisor — do not repeat these")
        List<String> questionsAlreadyAsked,
        String recommendedOpening,
        List<String> thingsNotToRepeat,
        List<String> talkingPoints,
        String nextBestAction,
        // --- DEMO-MODE intelligence extension (additive) ---
        @JsonPropertyDescription("1-2 line at-a-glance snapshot of the student (profile + intent + gap).")
        String studentSnapshot,
        @JsonPropertyDescription("The engine-provided profile — echo it back; do not invent fields not given.")
        StudentProfile profile,
        @JsonPropertyDescription("The engine-provided expectation gap — echo level + explanation; do not change the level.")
        ExpectationGap expectationGap,
        @JsonPropertyDescription("The engine-provided alternative universities (echo as-is); empty if none.")
        List<AlternativeUni> alternativeUniversities,
        @JsonPropertyDescription("The engine-provided Leap product opportunities (echo as-is); empty if none.")
        List<ProductOpportunity> opportunities
) {
}
