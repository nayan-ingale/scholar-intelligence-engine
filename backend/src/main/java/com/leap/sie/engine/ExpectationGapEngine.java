package com.leap.sie.engine;

import com.leap.sie.common.enums.MatchLevel;
import com.leap.sie.dto.engine.ExpectationGap;
import com.leap.sie.dto.llm.StudentProfile;
import com.leap.sie.entity.University;

import java.util.List;
import java.util.Locale;

/**
 * Pure, deterministic expectation-gap heuristic (DEMO-MODE intelligence extension — no Spring,
 * no I/O). Compares the student's {@link StudentProfile} against their shortlisted
 * {@link University} list on three axes and returns a single {@link ExpectationGap} verdict for the
 * counsellor AI Brief:
 *
 * <ol>
 *   <li><b>Budget vs. tuition</b> — budgetLpa vs. the cheapest shortlisted tuition.</li>
 *   <li><b>Backlogs vs. norms</b> — many backlogs are a risk for competitive universities.</li>
 *   <li><b>English-test status vs. requirements</b> — exam required by the shortlist but not
 *       taken / below the bar.</li>
 * </ol>
 *
 * <p>Each axis contributes a penalty; the summed penalty maps to HIGH (aligned) / MEDIUM / LOW
 * (unrealistic). LOW or flexibility triggers the alternative-university suggestions elsewhere.
 */
public final class ExpectationGapEngine {

    /** Backlog count above which we treat admissions risk as elevated. */
    private static final int BACKLOG_RISK_THRESHOLD = 3;

    public ExpectationGap evaluate(StudentProfile profile, List<University> shortlisted) {
        if (profile == null || shortlisted == null || shortlisted.isEmpty()) {
            return new ExpectationGap(MatchLevel.MEDIUM,
                    "Not enough profile or shortlist detail yet to assess fit — gather budget, "
                            + "academics, and test status to sharpen this.");
        }

        int penalty = 0;
        StringBuilder why = new StringBuilder();

        // 1. Budget vs. cheapest shortlisted tuition.
        Double minTuition = shortlisted.stream()
                .map(University::getTuitionLpa)
                .filter(t -> t != null)
                .min(Double::compareTo)
                .orElse(null);
        if (profile.budgetLpa() != null && minTuition != null) {
            double budget = profile.budgetLpa();
            if (budget < minTuition * 0.6) {
                penalty += 2;
                why.append("Budget (~").append((int) budget).append(" LPA) is well below the cheapest "
                        + "shortlisted tuition (~").append(minTuition.intValue()).append(" LPA). ");
            } else if (budget < minTuition) {
                penalty += 1;
                why.append("Budget (~").append((int) budget).append(" LPA) is a little under the "
                        + "shortlisted tuition (~").append(minTuition.intValue()).append(" LPA). ");
            }
        }

        // 2. Backlogs vs. competitiveness (lower ranking number = more competitive).
        Integer bestRank = shortlisted.stream()
                .map(University::getRanking)
                .filter(r -> r != null)
                .min(Integer::compareTo)
                .orElse(null);
        if (profile.backlogs() != null && profile.backlogs() > BACKLOG_RISK_THRESHOLD) {
            penalty += (bestRank != null && bestRank <= 10) ? 2 : 1;
            why.append(profile.backlogs()).append(" backlogs are above the comfortable norm for the "
                    + "shortlisted universities. ");
        }

        // 3. English test required but not satisfied.
        if (englishGap(profile, shortlisted)) {
            penalty += 1;
            why.append("An English test is required by the shortlist but is not yet taken or is below "
                    + "the expected score. ");
        }

        MatchLevel level = penalty >= 3 ? MatchLevel.LOW : penalty >= 1 ? MatchLevel.MEDIUM : MatchLevel.HIGH;
        if (why.length() == 0) {
            why.append("Budget, academics, and test status line up well with the shortlisted "
                    + "universities — expectations look realistic.");
        }
        return new ExpectationGap(level, why.toString().trim());
    }

    /** True when the shortlist requires an exam the profile hasn't satisfied. */
    private boolean englishGap(StudentProfile profile, List<University> shortlisted) {
        boolean anyRequired = shortlisted.stream()
                .map(University::getRequiredExam)
                .anyMatch(ExpectationGapEngine::isConcreteExam);
        if (!anyRequired) {
            return false;
        }
        String taken = profile.englishTest() == null ? null
                : profile.englishTest().trim().toUpperCase(Locale.ROOT);
        return taken == null || "NONE".equals(taken) || "UNKNOWN".equals(taken) || taken.isBlank();
    }

    private static boolean isConcreteExam(String raw) {
        if (raw == null) {
            return false;
        }
        String e = raw.trim().toUpperCase(Locale.ROOT);
        return "IELTS".equals(e) || "PTE".equals(e) || "DET".equals(e);
    }
}
