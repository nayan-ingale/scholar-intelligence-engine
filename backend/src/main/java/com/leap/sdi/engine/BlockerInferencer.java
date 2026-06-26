package com.leap.sdi.engine;

import com.leap.sdi.common.enums.BlockerType;
import com.leap.sdi.common.enums.ConcernLevel;
import com.leap.sdi.dto.engine.DecisionContext;
import com.leap.sdi.entity.StudentInsight;

/**
 * Candidate primary-blocker inference (LLD §12), PURE. Rules fuse the typed funnel state
 * (removals, missing docs, disengagement) AND the conversation signals lifted from
 * {@link StudentInsight}. Closed set only — FINANCIAL / FAMILY / COURSE_FIT / DOCUMENTS /
 * DISENGAGEMENT / COUNTRY / NONE. The engine proposes; Claude {@code reason} confirms/refines
 * within this set (never invents one outside it). No admit-chance, no comparison.
 */
public final class BlockerInferencer {

    /** Candidate blocker + a short, signal-grounded evidence string. */
    public record Inferred(BlockerType blocker, String evidence) {
    }

    private static boolean strong(ConcernLevel l) {
        return l == ConcernLevel.HIGH || l == ConcernLevel.MEDIUM;
    }

    private static int rank(ConcernLevel l) {
        if (l == null) {
            return 0;
        }
        return switch (l) {
            case HIGH -> 3;
            case MEDIUM -> 2;
            case LOW -> 1;
            case NONE -> 0;
        };
    }

    /**
     * Infer the candidate blocker. Priority: an explicit strong conversation concern wins;
     * otherwise fall back to funnel-shaped signals (disengagement, missing docs); else NONE.
     */
    public Inferred infer(DecisionContext ctx, int readiness) {
        StudentInsight in = ctx.insight();

        // 1) Conversation concerns — pick the strongest among the mapped set.
        if (in != null) {
            BlockerType best = BlockerType.NONE;
            int bestRank = 0;
            String evidence = null;

            // FINANCIAL covers both raw financial worry and ROI worry.
            int financialRank = Math.max(rank(in.getFinancialConcern()), rank(in.getRoiConcern()));
            if (financialRank > bestRank) {
                bestRank = financialRank;
                best = BlockerType.FINANCIAL;
                evidence = Boolean.TRUE.equals(in.getScholarshipInterest())
                        ? "Raised affordability/ROI concerns and is actively seeking scholarships."
                        : "Raised affordability/ROI concerns in the AI conversation.";
            }
            if (rank(in.getCourseFitConcern()) > bestRank) {
                bestRank = rank(in.getCourseFitConcern());
                best = BlockerType.COURSE_FIT;
                evidence = "Expressed doubt about course fit / needing more suitable options.";
            }
            if (rank(in.getCountryConcern()) > bestRank) {
                bestRank = rank(in.getCountryConcern());
                best = BlockerType.COUNTRY;
                evidence = "Undecided on destination country in the conversation.";
            }
            // VISA concern maps onto DOCUMENTS in the closed set (visa = documentation/process worry).
            if (rank(in.getVisaConcern()) > bestRank) {
                bestRank = rank(in.getVisaConcern());
                best = BlockerType.DOCUMENTS;
                evidence = "Anxious about visa / documentation and process timelines.";
            }

            if (bestRank >= 2) {
                return new Inferred(best, evidence);
            }
        }

        // 2) Funnel-shaped fallbacks.

        // Disengagement: low readiness with little forward signal.
        boolean lowEngagement = in != null && in.getEngagementLevel() != null && in.getEngagementLevel() < 35;
        if (readiness < 45 && (lowEngagement || (!ctx.attendedAppointment() && ctx.paymentsCount() == 0))) {
            return new Inferred(BlockerType.DISENGAGEMENT,
                    "Low engagement and stalled momentum — not progressing toward an application.");
        }

        // Documents: in/near application but no docs uploaded.
        boolean appPhase = ctx.stage() != null
                && (ctx.stage().ordinal() >= com.leap.sdi.common.enums.Stage.APPLICATION.ordinal());
        if (ctx.documentsCount() == 0 && (appPhase || ctx.paymentsCount() > 0)) {
            return new Inferred(BlockerType.DOCUMENTS,
                    "Has committed (payment/application stage) but no documents uploaded yet.");
        }

        // Course-fit: lots of removals relative to shortlist.
        if (ctx.removedCount() >= 2 && ctx.removedCount() >= ctx.shortlistCount()) {
            return new Inferred(BlockerType.COURSE_FIT,
                    "Removed more colleges than kept — current options are not landing.");
        }

        // A lone LOW conversation concern as the softest signal, if present.
        if (in != null) {
            if (strong(ConcernLevel.LOW) && rank(in.getFinancialConcern()) == 1) {
                return new Inferred(BlockerType.FINANCIAL, "Mild affordability concern mentioned.");
            }
        }

        return new Inferred(BlockerType.NONE, "No clear blocker — the student mainly needs a nudge to act.");
    }
}
