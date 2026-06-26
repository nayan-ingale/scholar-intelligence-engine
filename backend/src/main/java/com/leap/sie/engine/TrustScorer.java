package com.leap.sdi.engine;

import com.leap.sdi.common.enums.ConcernLevel;
import com.leap.sdi.dto.engine.DecisionContext;
import com.leap.sdi.dto.engine.SignalContribution;
import com.leap.sdi.dto.llm.StudentProfile;
import com.leap.sdi.entity.StudentInsight;

import java.util.ArrayList;
import java.util.List;

/**
 * Deterministic TRUST score (0–100), PURE — no Spring, no I/O. Relationship depth +
 * commitment. The engine owns the number; AI never free-picks it. Start at 0, add saturating
 * contributions, clamp 0..100, round to int. Emit ONE {@link SignalContribution} line per
 * non-zero term.
 *
 * <pre>
 * PINNED WEIGHT TABLE (implement EXACTLY — tests assert these):
 *   chat depth      : min(22, chatMessageCount * 3)            label "Conversation depth"
 *   profile shared  : min(20, round(knownProfileFields * 2.5)) label "Profile information shared"
 *   booking         : hasBooking ? 18 : 0                      label "Booked a counsellor session"
 *   attendance      : attendedAppointment ? 16 : 0             label "Attended counselling"
 *   documents       : min(12, documentsCount * 4)              label "Documents uploaded"
 *   financing       : hasFinancing ? 6 : 0                     label "Engaged with financing"
 *   openness        : min(10, concernsRaisedCount * 5)         label "Shared concerns openly"
 *   removals penalty: -min(10, removedCount * 4)               label "Colleges removed"
 * (knownProfileFields = count of non-null/non-blank StudentProfile fields, 0 if profile null)
 * (concernsRaisedCount = count of the 6 insight concerns non-null AND != NONE)
 * </pre>
 */
public final class TrustScorer {

    /**
     * Compute the 0–100 trust score and its per-signal breakdown.
     *
     * @param ctx the assembled engine input
     */
    public Scored score(DecisionContext ctx) {
        List<SignalContribution> contributions = new ArrayList<>();
        StudentInsight insight = ctx.insight();

        int chatMessageCount = ctx.chatMessageCount();
        int knownProfileFields = countKnownProfileFields(insight == null ? null : insight.getProfile());
        int concernsRaisedCount = countConcernsRaised(insight);

        int score = 0;

        // chat depth : min(22, chatMessageCount * 3)
        int chatDepth = Math.min(22, chatMessageCount * 3);
        if (chatDepth != 0) {
            contributions.add(new SignalContribution("Conversation depth", chatDepth));
            score += chatDepth;
        }

        // profile shared : min(20, round(knownProfileFields * 2.5))
        int profileShared = Math.min(20, (int) Math.round(knownProfileFields * 2.5));
        if (profileShared != 0) {
            contributions.add(new SignalContribution("Profile information shared", profileShared));
            score += profileShared;
        }

        // booking : hasBooking ? 18 : 0
        int booking = ctx.hasBooking() ? 18 : 0;
        if (booking != 0) {
            contributions.add(new SignalContribution("Booked a counsellor session", booking));
            score += booking;
        }

        // attendance : attendedAppointment ? 16 : 0
        int attendance = ctx.attendedAppointment() ? 16 : 0;
        if (attendance != 0) {
            contributions.add(new SignalContribution("Attended counselling", attendance));
            score += attendance;
        }

        // documents : min(12, documentsCount * 4)
        int documents = Math.min(12, ctx.documentsCount() * 4);
        if (documents != 0) {
            contributions.add(new SignalContribution("Documents uploaded", documents));
            score += documents;
        }

        // financing : hasFinancing ? 6 : 0
        int financing = ctx.hasFinancing() ? 6 : 0;
        if (financing != 0) {
            contributions.add(new SignalContribution("Engaged with financing", financing));
            score += financing;
        }

        // openness : min(10, concernsRaisedCount * 5)
        int openness = Math.min(10, concernsRaisedCount * 5);
        if (openness != 0) {
            contributions.add(new SignalContribution("Shared concerns openly", openness));
            score += openness;
        }

        // removals penalty : -min(10, removedCount * 4)
        int removalsPenalty = -Math.min(10, ctx.removedCount() * 4);
        if (removalsPenalty != 0) {
            contributions.add(new SignalContribution("Colleges removed", removalsPenalty));
            score += removalsPenalty;
        }

        // clamp 0..100
        if (score < 0) {
            score = 0;
        } else if (score > 100) {
            score = 100;
        }

        return new Scored(score, contributions);
    }

    /** Count non-null/non-blank StudentProfile fields; 0 if profile null. */
    private static int countKnownProfileFields(StudentProfile p) {
        if (p == null) {
            return 0;
        }
        int n = 0;
        if (p.graduationYear() != null) n++;
        if (notBlank(p.degree())) n++;
        if (notBlank(p.percentageOrCgpa())) n++;
        if (p.backlogs() != null) n++;
        if (p.educationGapYears() != null) n++;
        if (p.budgetLpa() != null) n++;
        if (notBlank(p.countryPreference())) n++;
        if (notBlank(p.preferredCourse())) n++;
        if (notBlank(p.intake())) n++;
        if (notBlank(p.careerGoal())) n++;
        if (notBlank(p.motivation())) n++;
        if (notBlank(p.englishTest())) n++;
        if (notBlank(p.englishTestScore())) n++;
        if (notBlank(p.flexibility())) n++;
        if (notBlank(p.dreamUniversity())) n++;
        return n;
    }

    /** Count of the 6 insight concerns that are non-null AND != NONE. */
    private static int countConcernsRaised(StudentInsight insight) {
        if (insight == null) {
            return 0;
        }
        int n = 0;
        if (raised(insight.getFinancialConcern())) n++;
        if (raised(insight.getRoiConcern())) n++;
        if (raised(insight.getVisaConcern())) n++;
        if (raised(insight.getPlacementConcern())) n++;
        if (raised(insight.getCountryConcern())) n++;
        if (raised(insight.getCourseFitConcern())) n++;
        return n;
    }

    private static boolean raised(ConcernLevel level) {
        return level != null && level != ConcernLevel.NONE;
    }

    private static boolean notBlank(String s) {
        return s != null && !s.isBlank();
    }

    /** Scorer output: the number and the visible breakdown. */
    public record Scored(int trust, List<SignalContribution> contributions) {
    }
}
