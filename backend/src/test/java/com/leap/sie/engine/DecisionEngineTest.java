package com.leap.sie.engine;

import com.leap.sie.common.enums.BlockerType;
import com.leap.sie.common.enums.Channel;
import com.leap.sie.common.enums.ConcernLevel;
import com.leap.sie.common.enums.Owner;
import com.leap.sie.common.enums.ReadinessBand;
import com.leap.sie.common.enums.Stage;
import com.leap.sie.dto.engine.DecisionContext;
import com.leap.sie.dto.engine.DeterministicDecision;
import com.leap.sie.entity.StudentInsight;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Credibility surface (LLD §12, task A): the pure engine must produce the expected
 * score-band / blocker / owner for representative archetypes from blueprint §6. These tests
 * pin the deterministic behaviour so the demo number is provably correct.
 */
class DecisionEngineTest {

    private final DecisionEngine engine = new DecisionEngine();

    /** Default research-ranked weights (mirrors what DataSeeder seeds into SignalWeight). */
    private static Map<String, Double> defaultWeights() {
        Map<String, Double> w = new HashMap<>();
        w.put(SignalKeys.STAGE, 30.0);
        w.put(SignalKeys.PAYMENT, 14.0);
        w.put(SignalKeys.SHORTLIST_FEEDBACK, 9.0);
        w.put(SignalKeys.BOOKING, 10.0);
        w.put(SignalKeys.ATTENDANCE, 9.0);
        w.put(SignalKeys.SHORTLIST, 8.0);
        w.put(SignalKeys.LIKE, 6.0);
        w.put(SignalKeys.DOCS, 8.0);
        w.put(SignalKeys.FINANCING, 7.0);
        w.put(SignalKeys.CHAT_ENGAGEMENT, 12.0);
        w.put(SignalKeys.EXPLORATION_DEPTH, 8.0);
        w.put(SignalKeys.STATED_INTENT, 10.0);
        w.put(SignalKeys.TRUST, 8.0);
        return w;
    }

    private static StudentInsight insight(int engagement, int trust, int confidence) {
        StudentInsight in = new StudentInsight();
        in.setEngagementLevel(engagement);
        in.setTrustLevel(trust);
        in.setConfidenceLevel(confidence);
        in.setFinancialConcern(ConcernLevel.NONE);
        in.setRoiConcern(ConcernLevel.NONE);
        in.setVisaConcern(ConcernLevel.NONE);
        in.setPlacementConcern(ConcernLevel.NONE);
        in.setCountryConcern(ConcernLevel.NONE);
        in.setCourseFitConcern(ConcernLevel.NONE);
        in.setConversationSummary("Seed conversation summary.");
        return in;
    }

    private DecisionContext ctx(Stage stage, StudentInsight in, int shortlist, int liked, int removed,
                                int docs, int payments, boolean financing, boolean booking, boolean attended) {
        return new DecisionContext("stu", LocalDate.of(2026, 6, 26), stage, in,
                shortlist, liked, removed, docs, payments, financing, booking, attended,
                List.of(), defaultWeights(),
                0, List.of(), List.of());
    }

    @Test
    void highIntentReadyToApply_isHot_noBlocker_humanCall() {
        // Archetype #1/#15: shortlist finalised, paid, attended, high engagement & confidence.
        StudentInsight in = insight(88, 85, 90);
        DecisionContext ctx = ctx(Stage.APPLICATION, in, 5, 6, 0, 3, 1, false, true, true);

        DeterministicDecision d = engine.evaluate(ctx);

        assertEquals(ReadinessBand.HOT, d.band(), "ready-to-apply should be HOT (≥80)");
        assertTrue(d.readiness() >= 80, "readiness should be ≥80, was " + d.readiness());
        assertEquals(BlockerType.NONE, d.candidateBlocker(), "no blocker — needs a push");
        assertEquals(Owner.COUNSELLOR, d.candidateOwner());
        assertEquals(Channel.CALL, d.candidateChannel());
        assertFalse(d.contributions().isEmpty(), "contributions breakdown must be present");
    }

    @Test
    void financialConcern_routesToFinanceCounsellorCall() {
        // Archetype #2/#10: counselling done, but HIGH financial + ROI concern, scholarship-seeking.
        StudentInsight in = insight(70, 60, 55);
        in.setFinancialConcern(ConcernLevel.HIGH);
        in.setRoiConcern(ConcernLevel.MEDIUM);
        in.setScholarshipInterest(true);
        DecisionContext ctx = ctx(Stage.COUNSELLING, in, 3, 4, 0, 1, 0, true, true, true);

        DeterministicDecision d = engine.evaluate(ctx);

        assertEquals(BlockerType.FINANCIAL, d.candidateBlocker());
        assertEquals(Owner.FINANCE_COUNSELLOR, d.candidateOwner(), "financial → finance counsellor");
        assertEquals(Channel.CALL, d.candidateChannel());
    }

    @Test
    void ghosting_isAtRisk_disengagement_aiCall() {
        // Archetype #5/#13: booked but never progressed, very low engagement, no payment/attendance.
        StudentInsight in = insight(20, 25, 15);
        DecisionContext ctx = ctx(Stage.SHORTLISTING, in, 1, 1, 0, 0, 0, false, false, false);

        DeterministicDecision d = engine.evaluate(ctx);

        assertEquals(ReadinessBand.AT_RISK, d.band(), "ghosting should be AT_RISK (<40), was " + d.readiness());
        assertEquals(BlockerType.DISENGAGEMENT, d.candidateBlocker());
        assertEquals(Owner.AI_AGENT, d.candidateOwner(), "disengaged + low → AI re-engagement");
        assertEquals(Channel.AI_CALL, d.candidateChannel());
    }

    @Test
    void documentPending_routesToWhatsapp() {
        // Archetype #4: paid (committed), in application phase, but no documents uploaded.
        StudentInsight in = insight(60, 65, 60);
        DecisionContext ctx = ctx(Stage.APPLICATION, in, 4, 5, 0, 0, 1, false, true, true);

        DeterministicDecision d = engine.evaluate(ctx);

        assertEquals(BlockerType.DOCUMENTS, d.candidateBlocker());
        assertEquals(Owner.COUNSELLOR, d.candidateOwner());
        assertEquals(Channel.WHATSAPP, d.candidateChannel(), "documents → WhatsApp checklist");
    }

    @Test
    void countryUndecided_routesToCounsellorCall() {
        // Archetype #12: discovery, HIGH country concern, otherwise engaged.
        StudentInsight in = insight(65, 60, 50);
        in.setCountryConcern(ConcernLevel.HIGH);
        DecisionContext ctx = ctx(Stage.EXPLORING, in, 2, 3, 0, 0, 0, false, false, false);

        DeterministicDecision d = engine.evaluate(ctx);

        assertEquals(BlockerType.COUNTRY, d.candidateBlocker());
        assertEquals(Owner.COUNSELLOR, d.candidateOwner());
        assertEquals(Channel.CALL, d.candidateChannel());
    }

    @Test
    void scoreIsClampedAndBanded() {
        // Sanity: an empty-ish context stays within [0,100] and is AT_RISK/COOL, never negative.
        StudentInsight in = insight(0, 0, 0);
        DeterministicDecision d = engine.evaluate(ctx(Stage.EXPLORING, in, 0, 0, 0, 0, 0, false, false, false));
        assertTrue(d.readiness() >= 0 && d.readiness() <= 100);
        assertEquals(ReadinessScorer.band(d.readiness()), d.band());
    }
}
