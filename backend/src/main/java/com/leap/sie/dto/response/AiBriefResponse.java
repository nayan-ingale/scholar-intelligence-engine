package com.leap.sie.dto.response;

import com.leap.sie.dto.engine.AlternativeUni;
import com.leap.sie.dto.engine.ExpectationGap;
import com.leap.sie.dto.engine.ProductOpportunity;
import com.leap.sie.dto.llm.StudentProfile;

import java.time.Instant;
import java.util.List;

/**
 * AI Brief payload for the counsellor (LLD §9 MeetingPrepResponse, renamed to AI Brief).
 * The {@code /students/{id}/ai-brief} endpoint response.
 *
 * <p>DEMO-MODE intelligence extension (additive): also carries the {@code studentSnapshot},
 * the extracted {@code profile}, the {@code expectationGap}, the counsellor-only
 * {@code alternativeUniversities}, and the matched {@code opportunities}. Existing fields are
 * unchanged so the FE keeps working.
 */
public record AiBriefResponse(
        String studentId,
        String conversationSummary,
        List<String> studentGoals,
        List<String> mainConcerns,
        String behaviourSummary,
        List<String> questionsAlreadyAsked,
        String recommendedOpening,
        List<String> thingsNotToRepeat,
        List<String> talkingPoints,
        String nextBestAction,
        // --- DEMO-MODE intelligence extension (additive) ---
        String studentSnapshot,
        StudentProfile profile,
        ExpectationGap expectationGap,
        List<AlternativeUni> alternativeUniversities,
        List<ProductOpportunity> opportunities,
        Instant preparedAt
) {
}
