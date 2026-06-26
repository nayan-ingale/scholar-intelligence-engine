package com.leap.sdi.dto.response;

import com.fasterxml.jackson.databind.JsonNode;
import com.leap.sdi.common.enums.Stage;

import java.util.List;

/**
 * Full counsellor student-detail payload (LLD §9). Includes the live AI Brief
 * (renamed from {@code meetingPrep}) alongside the decision. Timeline is the computed
 * union of typed signals + chat turns + booking.
 */
public record StudentDetailResponse(
        StudentProfileDto profile,
        Stage currentStage,
        List<String> journey,
        List<TimelineItem> timeline,
        JsonNode signalsSummary,
        DecisionResponse decision,
        AiBriefResponse aiBrief,
        List<OutcomeDto> previousOutcomes
) {
}
