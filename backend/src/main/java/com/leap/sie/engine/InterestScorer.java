package com.leap.sie.engine;

import com.leap.sie.dto.engine.DecisionContext;
import com.leap.sie.dto.engine.SignalContribution;

import java.util.ArrayList;
import java.util.List;

/**
 * Deterministic INTEREST score (0–100), PURE — no Spring, no I/O. Observable exploration +
 * engagement only. The engine owns the number; AI never free-picks it. Start at 0, add
 * saturating contributions, clamp 0..100, round to int. Emit ONE {@link SignalContribution}
 * line per non-zero term.
 *
 * <pre>
 * PINNED WEIGHT TABLE (implement EXACTLY — tests assert these):
 *   time spent      : min(20, round(timeSpentSec / 30.0))     label "Time spent exploring"
 *   unis viewed     : min(18, viewedCount * 3)                 label "Universities viewed"
 *   courses liked   : min(16, likedCount * 4)                  label "Courses liked"
 *   shortlisted     : min(16, shortlistCount * 5)              label "Colleges shortlisted"
 *   filters applied : min(10, round(filtersCount * 3.5))       label "Filters applied"
 *   comparisons     : min(12, comparedCount * 6)               label "Universities compared"
 *   chat depth      : min(18, round(chatMessageCount * 2.5))   label "Chat engagement depth"
 * (counts viewed/compared/filters from insight lists; null-safe → 0)
 * </pre>
 */
public final class InterestScorer {

    /**
     * Compute the 0–100 interest score and its per-signal breakdown.
     *
     * @param ctx the assembled engine input
     */
    public Scored score(DecisionContext ctx) {
        List<SignalContribution> contributions = new ArrayList<>();
        var insight = ctx.insight();

        int timeSpentSec = insight != null && insight.getTimeSpentSec() != null
                ? insight.getTimeSpentSec() : 0;
        int viewedCount = insight != null && insight.getUniversitiesViewed() != null
                ? insight.getUniversitiesViewed().size() : 0;
        int comparedCount = insight != null && insight.getUniversitiesCompared() != null
                ? insight.getUniversitiesCompared().size() : 0;
        int filtersCount = insight != null && insight.getFiltersApplied() != null
                ? insight.getFiltersApplied().size() : 0;

        int score = 0;

        int timePts = Math.min(20, (int) Math.round(timeSpentSec / 30.0));
        if (timePts != 0) {
            score += timePts;
            contributions.add(new SignalContribution("Time spent exploring", timePts));
        }

        int viewedPts = Math.min(18, viewedCount * 3);
        if (viewedPts != 0) {
            score += viewedPts;
            contributions.add(new SignalContribution("Universities viewed", viewedPts));
        }

        int likedPts = Math.min(16, ctx.likedCount() * 4);
        if (likedPts != 0) {
            score += likedPts;
            contributions.add(new SignalContribution("Courses liked", likedPts));
        }

        int shortlistPts = Math.min(16, ctx.shortlistCount() * 5);
        if (shortlistPts != 0) {
            score += shortlistPts;
            contributions.add(new SignalContribution("Colleges shortlisted", shortlistPts));
        }

        int filterPts = Math.min(10, (int) Math.round(filtersCount * 3.5));
        if (filterPts != 0) {
            score += filterPts;
            contributions.add(new SignalContribution("Filters applied", filterPts));
        }

        int comparePts = Math.min(12, comparedCount * 6);
        if (comparePts != 0) {
            score += comparePts;
            contributions.add(new SignalContribution("Universities compared", comparePts));
        }

        int chatPts = Math.min(18, (int) Math.round(ctx.chatMessageCount() * 2.5));
        if (chatPts != 0) {
            score += chatPts;
            contributions.add(new SignalContribution("Chat engagement depth", chatPts));
        }

        score = Math.max(0, Math.min(100, score));
        return new Scored(score, contributions);
    }

    /** Scorer output: the number and the visible breakdown. */
    public record Scored(int interest, List<SignalContribution> contributions) {
    }
}
