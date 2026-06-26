package com.leap.sie.engine;

import com.leap.sie.common.enums.BlockerType;
import com.leap.sie.dto.engine.DecisionContext;
import com.leap.sie.dto.llm.StudentProfile;
import com.leap.sie.entity.StudentInsight;

/**
 * Deterministic CONFIDENCE — "how well we understand this student" (0–100), PURE — no Spring,
 * no I/O. The engine owns this number; AI no longer contributes to it (no blend).
 *
 * <pre>
 * PINNED WEIGHT TABLE (implemented EXACTLY):
 *   baseline 20
 *   known profile fields : min(30, knownProfileFields * 3)   label "Profile fields known"
 *   conversation depth   : min(20, chatMessageCount * 3)     label "Conversation depth"
 *   signal density       : min(20, funnelDensity * 4)        label "Funnel signal density"
 *        funnelDensity = count of: payments>0, hasBooking, attended, shortlist>0, liked>0,
 *                                  docs>0, financing
 *   conversation summary : (summary present) ? 5 : 0         label "Conversation summary captured"
 *   prior outcomes       : (previousOutcomes non-empty) ? 5 : 0 label "Prior outcome ground-truth"
 *   blocker clarity      : (blocker != NONE) ? +5 : 0        label "Clear blocker identified"
 *   clamp 0..100.
 * </pre>
 *
 * <p>The {@code BlockerType} param is retained so callers compile; a clear (non-NONE) blocker
 * adds a small +5 ("Clear blocker identified").
 */
public final class ConfidenceCalculator {

    /**
     * @param ctx     the engine input
     * @param blocker the inferred candidate blocker (a clear blocker raises confidence)
     */
    public int baseConfidence(DecisionContext ctx, BlockerType blocker) {
        double score = 20; // baseline

        // Known profile fields — how much of the student we actually know.
        int knownProfileFields = knownProfileFields(ctx);
        score += Math.min(30, knownProfileFields * 3);

        // Conversation depth — a richer conversation gives us more to stand on.
        score += Math.min(20, ctx.chatMessageCount() * 3);

        // Funnel signal density — concrete actions sharpen our read.
        int funnelDensity = 0;
        if (ctx.paymentsCount() > 0) {
            funnelDensity++;
        }
        if (ctx.hasBooking()) {
            funnelDensity++;
        }
        if (ctx.attendedAppointment()) {
            funnelDensity++;
        }
        if (ctx.shortlistCount() > 0) {
            funnelDensity++;
        }
        if (ctx.likedCount() > 0) {
            funnelDensity++;
        }
        if (ctx.documentsCount() > 0) {
            funnelDensity++;
        }
        if (ctx.hasFinancing()) {
            funnelDensity++;
        }
        score += Math.min(20, funnelDensity * 4);

        // Conversation summary captured.
        StudentInsight in = ctx.insight();
        if (in != null && in.getConversationSummary() != null && !in.getConversationSummary().isBlank()) {
            score += 5;
        }

        // Prior outcomes give ground truth to lean on.
        if (ctx.previousOutcomes() != null && !ctx.previousOutcomes().isEmpty()) {
            score += 5;
        }

        // Clear blocker identified — more actionable than NONE.
        if (blocker != null && blocker != BlockerType.NONE) {
            score += 5;
        }

        return (int) Math.round(Math.max(0, Math.min(100, score)));
    }

    /** Count of non-null/non-blank {@link StudentProfile} fields; 0 if profile null. */
    private static int knownProfileFields(DecisionContext ctx) {
        StudentInsight in = ctx.insight();
        StudentProfile p = in == null ? null : in.getProfile();
        if (p == null) {
            return 0;
        }
        int n = 0;
        n += present(p.graduationYear());
        n += present(p.degree());
        n += present(p.percentageOrCgpa());
        n += present(p.backlogs());
        n += present(p.educationGapYears());
        n += present(p.budgetLpa());
        n += present(p.countryPreference());
        n += present(p.preferredCourse());
        n += present(p.intake());
        n += present(p.careerGoal());
        n += present(p.motivation());
        n += present(p.englishTest());
        n += present(p.englishTestScore());
        n += present(p.flexibility());
        n += present(p.dreamUniversity());
        return n;
    }

    private static int present(Object v) {
        if (v == null) {
            return 0;
        }
        if (v instanceof String s) {
            return s.isBlank() ? 0 : 1;
        }
        return 1;
    }
}
