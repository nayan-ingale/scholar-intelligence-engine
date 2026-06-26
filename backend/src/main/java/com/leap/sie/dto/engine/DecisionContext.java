package com.leap.sdi.dto.engine;

import com.leap.sdi.common.enums.Stage;
import com.leap.sdi.entity.Outcome;
import com.leap.sdi.entity.StudentInsight;
import com.leap.sdi.entity.University;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * Engine input (LLD §9/§12): typed funnel signals + conversation signals + exploration
 * signals + previousOutcomes. JSON-serialisable so it doubles as the Claude payload and
 * {@code LlmInteraction.request}. Assembled by {@code DecisionService} (Wave 2); the pure
 * engine reads values only — no I/O.
 *
 * @param signalWeights tunable weights (signal key → weight), read from SignalWeight rows
 *                      and passed into the pure engine.
 */
public record DecisionContext(
        String studentId,
        LocalDate forDate,
        Stage stage,
        // Conversation + exploration signals live on the singleton insight.
        StudentInsight insight,
        // Typed funnel counts/flags the engine scores (lightweight, JSON-friendly).
        int shortlistCount,
        int likedCount,
        int removedCount,
        int documentsCount,
        int paymentsCount,
        boolean hasFinancing,
        boolean hasBooking,
        boolean attendedAppointment,
        List<Outcome> previousOutcomes,
        Map<String, Double> signalWeights,
        // v2 deterministic-scorer inputs (Spine wave). Loaded by DecisionTx, passed in I/O-free.
        /** Count of USER chat messages — conversation depth signal. */
        int chatMessageCount,
        /** Resolved University rows the student shortlisted (non-removed). */
        List<University> shortlistedUniversities,
        /** Full university catalog (for catalog-relative fit/severity reasoning). */
        List<University> catalog
) {
}
