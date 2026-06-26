package com.leap.sie.dto.response;

import com.leap.sie.common.enums.ConcernLevel;
import com.leap.sie.dto.engine.ProductOpportunity;
import com.leap.sie.dto.llm.ConversationSignals;
import com.leap.sie.dto.llm.StudentProfile;
import com.leap.sie.llm.PromptBuilder;

import java.util.List;

/**
 * FE-facing slice of the AI's already-computed conversation signals (LLD §9), surfaced so the
 * student's Live Intelligence Panel can light up. Purely additive read-model: it carries no new
 * state and changes no behaviour — it re-shapes the existing {@link ConversationSignals} the engine
 * already produces into the optional payload the frontend reads off the advisor/conversation
 * responses (mirrors the FE {@code AdvisorSignals} shape). Every field is nullable; when the source
 * signals are absent the whole digest is {@code null} and the FE shows its "Learning…" shimmer.
 *
 * <p>DEMO-MODE intelligence extension (additive): also carries the live {@code profile} (built from
 * the chat), the human {@code missingFields} labels (still-null high-value profile fields — drives
 * the FE live Student Profile panel), and the {@code recommendedOpportunity} (drives the student
 * "Learn with Leap" card). All nullable.
 */
public record AdvisorSignalsDigest(
        String primaryConcern,
        Integer interestLevel,
        Integer trustLevel,
        String behaviourSummary,
        String financialConcern,
        String countryPreference,
        String coursePreference,
        // --- DEMO-MODE intelligence extension (additive) ---
        StudentProfile profile,
        List<String> missingFields,
        ProductOpportunity recommendedOpportunity
) {

    /**
     * Re-shape live {@link ConversationSignals} into the FE digest (no profile/opportunity).
     * Returns {@code null} when the input is {@code null}. Kept for callers that only have signals.
     */
    public static AdvisorSignalsDigest from(ConversationSignals s) {
        return from(s, null, null);
    }

    /**
     * Full digest: signals + the live {@link StudentProfile} + the matched
     * {@link ProductOpportunity}. Returns {@code null} only when there is NOTHING to show (no
     * signals AND no profile) so the FE keeps its shimmer; otherwise builds a digest, lighting up
     * whichever parts exist.
     */
    public static AdvisorSignalsDigest from(ConversationSignals s, StudentProfile profile,
                                            ProductOpportunity opportunity) {
        if (s == null && profile == null) {
            return null;
        }
        String financialConcern = s != null && isPresent(s.financialConcern())
                ? s.financialConcern().name() : null;
        List<String> missing = PromptBuilder.missingProfileLabels(profile);
        return new AdvisorSignalsDigest(
                s == null ? null : primaryConcern(s),
                s == null ? null : s.engagementLevel(),
                s == null ? null : s.trustLevel(),
                s == null ? null : s.conversationSummary(),
                financialConcern,
                s == null ? null : s.countryPreference(),
                s == null ? null : s.coursePreference(),
                profile,
                missing,
                opportunity
        );
    }

    /**
     * The dominant non-NONE concern, chosen by highest {@link ConcernLevel} (HIGH &gt; MEDIUM &gt;
     * LOW). Financial and ROI are folded into one "Financial / ROI" candidate at their stronger
     * level. Returns {@code null} when every concern is NONE.
     */
    private static String primaryConcern(ConversationSignals s) {
        Candidate winner = null;
        winner = consider(winner, "Financial / ROI", max(s.financialConcern(), s.roiConcern()));
        winner = consider(winner, "Visa", s.visaConcern());
        winner = consider(winner, "Placements", s.placementConcern());
        winner = consider(winner, "Country fit", s.countryConcern());
        winner = consider(winner, "Course fit", s.courseFitConcern());
        return winner == null ? null : winner.label();
    }

    /** Keep {@code current} unless {@code level} is present and strictly stronger. First-wins on ties. */
    private static Candidate consider(Candidate current, String label, ConcernLevel level) {
        if (!isPresent(level)) {
            return current;
        }
        if (current == null || level.compareTo(current.level()) > 0) {
            return new Candidate(label, level);
        }
        return current;
    }

    /** The stronger of two concern levels, treating {@code null} as NONE. */
    private static ConcernLevel max(ConcernLevel a, ConcernLevel b) {
        ConcernLevel na = a == null ? ConcernLevel.NONE : a;
        ConcernLevel nb = b == null ? ConcernLevel.NONE : b;
        return na.compareTo(nb) >= 0 ? na : nb;
    }

    private static boolean isPresent(ConcernLevel level) {
        return level != null && level != ConcernLevel.NONE;
    }

    private record Candidate(String label, ConcernLevel level) {
    }
}
