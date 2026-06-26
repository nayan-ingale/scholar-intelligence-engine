package com.leap.sdi.engine;

import com.leap.sdi.common.enums.ConcernLevel;
import com.leap.sdi.common.enums.ReadinessBand;
import com.leap.sdi.common.enums.Stage;
import com.leap.sdi.dto.engine.DecisionContext;
import com.leap.sdi.dto.engine.SignalContribution;
import com.leap.sdi.entity.StudentInsight;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Deterministic readiness score (LLD §12), PURE — no Spring, no I/O.
 *
 * <pre>
 *   readiness = clamp(0, 100, baseline + &Sigma;_signal ( weight[s] &times; normalize(value) ))
 * </pre>
 *
 * <p>Every term becomes one visible {@link SignalContribution} line (positive or negative),
 * because explainability is non-negotiable. Inputs are the v1 typed funnel signals (stage,
 * payment, shortlist-feedback, booking, attendance, shortlist, like, docs, financing) plus the
 * v2 conversation/exploration signals lifted from {@link StudentInsight} (chat engagement,
 * exploration depth, stated intent, trust). The number is always the engine's; Claude only
 * reasons about it.
 */
public final class ReadinessScorer {

    /** A small floor so an early-but-engaged student is not flat zero. */
    private static final int BASELINE = 8;

    /** Normalised stage progress 0..1 — later funnel stage ⇒ closer to applying. */
    private static double stageProgress(Stage stage) {
        if (stage == null) {
            return 0.0;
        }
        return switch (stage) {
            case EXPLORING -> 0.15;
            case SHORTLISTING -> 0.35;
            case COUNSELLING -> 0.60;
            case APPLICATION -> 0.85;
            case ADMITS, FINANCING, VISA, PRE_DEPARTURE, ENROLLED -> 1.0;
            case DROPPED -> 0.05;
        };
    }

    private static double clamp01(double v) {
        return Math.max(0.0, Math.min(1.0, v));
    }

    private static double weight(Map<String, Double> weights, String key) {
        Double w = weights == null ? null : weights.get(key);
        return w == null ? SignalKeys.DEFAULT_WEIGHT : w;
    }

    /**
     * Compute the 0–100 readiness, its band, and the per-signal breakdown.
     *
     * <p>v2 rewire (Spine wave): the conversation-driven inputs are now the DETERMINISTIC engine
     * scores, not the raw AI insight levels — Readiness is fully deterministic:
     * <ul>
     *   <li>CHAT_ENGAGEMENT ← {@code interest / 100.0}</li>
     *   <li>TRUST           ← {@code trust / 100.0}</li>
     *   <li>STATED_INTENT   ← {@code understanding / 100.0} (ConfidenceCalculator proxy)</li>
     *   <li>EXPLORATION_DEPTH ← unchanged (already deterministic)</li>
     *   <li>concern drags   ← {@code derivedConcerns} (ConcernSeverityDeriver), NOT raw insight</li>
     * </ul>
     *
     * @param ctx             the assembled engine input (counts/flags + insight + weights)
     * @param interest        engine InterestScorer score 0–100 → CHAT_ENGAGEMENT input
     * @param trust           engine TrustScorer score 0–100 → TRUST input
     * @param understanding   engine ConfidenceCalculator score 0–100 → STATED_INTENT input
     * @param derivedConcerns engine-owned concern severities → concern drags
     */
    public Scored score(DecisionContext ctx, int interest, int trust, int understanding,
                        ConcernSeverityDeriver.Derived derivedConcerns) {
        Map<String, Double> w = ctx.signalWeights();
        StudentInsight insight = ctx.insight();
        List<SignalContribution> contributions = new ArrayList<>();
        double total = BASELINE;

        // --- v1 typed funnel signals ---

        // STAGE — dominant positive driver.
        double stagePts = weight(w, SignalKeys.STAGE) * stageProgress(ctx.stage());
        total += stagePts;
        contributions.add(new SignalContribution("Counselling stage", round(stagePts)));

        // PAYMENT — a hard commitment signal.
        if (ctx.paymentsCount() > 0) {
            double pts = weight(w, SignalKeys.PAYMENT) * Math.min(1.0, ctx.paymentsCount() / 1.0);
            total += pts;
            contributions.add(new SignalContribution("Paid (fee / deposit)", round(pts)));
        }

        // BOOKING — booked a counsellor.
        if (ctx.hasBooking()) {
            double pts = weight(w, SignalKeys.BOOKING);
            total += pts;
            contributions.add(new SignalContribution("Counsellor session booked", round(pts)));
        }

        // ATTENDANCE — actually attended.
        if (ctx.attendedAppointment()) {
            double pts = weight(w, SignalKeys.ATTENDANCE);
            total += pts;
            contributions.add(new SignalContribution("Attended counselling", round(pts)));
        }

        // SHORTLIST — colleges shortlisted (depth-capped).
        if (ctx.shortlistCount() > 0) {
            double pts = weight(w, SignalKeys.SHORTLIST) * Math.min(1.0, ctx.shortlistCount() / 4.0);
            total += pts;
            contributions.add(new SignalContribution("Colleges shortlisted", round(pts)));
        }

        // LIKE — courses liked (depth-capped).
        if (ctx.likedCount() > 0) {
            double pts = weight(w, SignalKeys.LIKE) * Math.min(1.0, ctx.likedCount() / 5.0);
            total += pts;
            contributions.add(new SignalContribution("Courses liked", round(pts)));
        }

        // DOCS — documents uploaded (readiness toward application).
        if (ctx.documentsCount() > 0) {
            double pts = weight(w, SignalKeys.DOCS) * Math.min(1.0, ctx.documentsCount() / 3.0);
            total += pts;
            contributions.add(new SignalContribution("Documents uploaded", round(pts)));
        }

        // FINANCING — engaged with loan/financing (mild positive: they are planning to pay).
        if (ctx.hasFinancing()) {
            double pts = weight(w, SignalKeys.FINANCING) * 0.6;
            total += pts;
            contributions.add(new SignalContribution("Financing in progress", round(pts)));
        }

        // SHORTLIST_FEEDBACK negative — removing colleges signals dissatisfaction / churn risk.
        if (ctx.removedCount() > 0) {
            double pts = -weight(w, SignalKeys.SHORTLIST_FEEDBACK) * Math.min(1.0, ctx.removedCount() / 3.0);
            total += pts;
            contributions.add(new SignalContribution("Colleges removed (dissatisfaction)", round(pts)));
        }

        // --- v2 conversation / exploration signals (now DETERMINISTIC, Spine rewire) ---

        // CHAT_ENGAGEMENT — engine InterestScorer (replaces raw AI engagementLevel).
        double engPts = weight(w, SignalKeys.CHAT_ENGAGEMENT) * clamp01(interest / 100.0);
        if (engPts != 0) {
            total += engPts;
            contributions.add(new SignalContribution("Engagement (engine interest)", round(engPts)));
        }

        // TRUST — engine TrustScorer (replaces raw AI trustLevel).
        double trustPts = weight(w, SignalKeys.TRUST) * clamp01(trust / 100.0);
        if (trustPts != 0) {
            total += trustPts;
            contributions.add(new SignalContribution("Trust in guidance", round(trustPts)));
        }

        // EXPLORATION_DEPTH — viewed + compared + filters applied (unchanged, deterministic).
        if (insight != null) {
            double depth = explorationDepth(insight);
            double depthPts = weight(w, SignalKeys.EXPLORATION_DEPTH) * depth;
            if (depthPts != 0) {
                total += depthPts;
                contributions.add(new SignalContribution("Exploration depth", round(depthPts)));
            }
        }

        // STATED_INTENT — engine understanding/confidence (replaces raw AI confidenceLevel).
        double intentPts = weight(w, SignalKeys.STATED_INTENT) * clamp01(understanding / 100.0);
        if (intentPts != 0) {
            total += intentPts;
            contributions.add(new SignalContribution("Stated intent / confidence", round(intentPts)));
        }

        // Negative concern drags — engine-owned severities (ConcernSeverityDeriver), NOT raw insight.
        if (derivedConcerns != null) {
            int finDrag = concernDrag(derivedConcerns.financial());
            if (finDrag != 0) {
                total += finDrag;
                contributions.add(new SignalContribution("Financial concern (derived)", finDrag));
            }
            int countryDrag = concernDrag(derivedConcerns.country());
            if (countryDrag != 0) {
                total += countryDrag;
                contributions.add(new SignalContribution("Country uncertainty (derived)", countryDrag));
            }
            int courseDrag = concernDrag(derivedConcerns.courseFit());
            if (courseDrag != 0) {
                total += courseDrag;
                contributions.add(new SignalContribution("Course-fit doubt (derived)", courseDrag));
            }
        }

        int readiness = (int) Math.round(Math.max(0, Math.min(100, total)));
        return new Scored(readiness, band(readiness), contributions);
    }

    /** Exploration depth as 0..1 from the insight's viewed/compared/filter lists. */
    private static double explorationDepth(StudentInsight insight) {
        int viewed = insight.getUniversitiesViewed() == null ? 0 : insight.getUniversitiesViewed().size();
        int compared = insight.getUniversitiesCompared() == null ? 0 : insight.getUniversitiesCompared().size();
        int filters = insight.getFiltersApplied() == null ? 0 : insight.getFiltersApplied().size();
        double raw = viewed * 0.6 + compared * 1.0 + filters * 0.5;
        return clamp01(raw / 8.0);
    }

    /** A bounded negative drag for a strong concern (only MED/HIGH bite the score). */
    private static int concernDrag(ConcernLevel level) {
        if (level == null) {
            return 0;
        }
        return switch (level) {
            case HIGH -> -8;
            case MEDIUM -> -4;
            case LOW, NONE -> 0;
        };
    }

    /** Bands: HOT ≥80 · WARM 60–79 · COOL 40–59 · AT_RISK <40 (LLD §12). */
    public static ReadinessBand band(int readiness) {
        if (readiness >= 80) {
            return ReadinessBand.HOT;
        }
        if (readiness >= 60) {
            return ReadinessBand.WARM;
        }
        if (readiness >= 40) {
            return ReadinessBand.COOL;
        }
        return ReadinessBand.AT_RISK;
    }

    private static int round(double v) {
        return (int) Math.round(v);
    }

    /** Scorer output: the number, its band, and the visible breakdown. */
    public record Scored(int readiness, ReadinessBand band, List<SignalContribution> contributions) {
    }
}
