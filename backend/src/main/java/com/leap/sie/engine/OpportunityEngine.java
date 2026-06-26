package com.leap.sie.engine;

import com.leap.sie.common.enums.OpportunityType;
import com.leap.sie.dto.engine.ProductOpportunity;
import com.leap.sie.dto.llm.StudentProfile;
import com.leap.sie.entity.University;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Pure, reusable opportunity matcher (DEMO-MODE intelligence extension, LLD-frozen-architecture
 * compatible — no new tables, no Spring, no I/O). Maps a student's {@link StudentProfile} against
 * their shortlisted/target {@link University} list and returns the {@link ProductOpportunity}
 * recommendations that are <em>contextually relevant</em> — empty otherwise.
 *
 * <p><b>Rule v1 (English test prep):</b> if a shortlisted/target university requires an exam
 * (IELTS|PTE|DET) AND the student's profile shows that exam not taken (englishTest NONE/UNKNOWN/null)
 * <em>or</em> a score below the university's {@code minScore}, recommend the matching prep:
 * IELTS&rarr;{@code IELTS_LIY}, PTE&rarr;{@code PTE_LIY}, DET&rarr;{@code DET_PREP}. The reason names
 * the dominant required exam ("Most of your shortlisted universities require an IELTS score.").
 * LOAN / VISA / SCHOLARSHIP / ACCOMMODATION are easy-to-add rule stubs (see {@code #ruleStubs}).
 */
public final class OpportunityEngine {

    /** Leap "learn-it-yourself" / product deep links. */
    public static final String IELTS_LIY_URL = "https://leapscholar.com/ielts-course-learn-it-yourself";
    public static final String PTE_LIY_URL = "https://leapscholar.com/pte";
    public static final String DET_PREP_URL = "https://leapscholar.com/duolingo-english-test";

    /**
     * @param profile          the student's profile (may be null / sparse — unknowns are null)
     * @param targetUniversities the shortlisted/target universities (each may carry requiredExam + minScore)
     * @return the relevant opportunities (possibly empty); never null
     */
    public List<ProductOpportunity> match(StudentProfile profile, List<University> targetUniversities) {
        List<ProductOpportunity> out = new ArrayList<>();

        ProductOpportunity testPrep = englishTestPrep(profile, targetUniversities);
        if (testPrep != null) {
            out.add(testPrep);
        }
        // Future rules (loan / visa / scholarship / accommodation) plug in here — see #ruleStubs.
        return out;
    }

    /** Rule v1 — English test prep, only when contextually relevant. */
    private ProductOpportunity englishTestPrep(StudentProfile profile, List<University> unis) {
        if (unis == null || unis.isEmpty()) {
            return null;
        }
        // Count required exams across the shortlist; pick the dominant one.
        Map<String, Integer> counts = new LinkedHashMap<>();
        Map<String, Integer> maxMinScore = new LinkedHashMap<>();
        for (University u : unis) {
            String exam = normalizeExam(u.getRequiredExam());
            if (exam == null) {
                continue;
            }
            counts.merge(exam, 1, Integer::sum);
            if (u.getMinScore() != null) {
                maxMinScore.merge(exam, u.getMinScore(), Math::max);
            }
        }
        if (counts.isEmpty()) {
            return null;
        }
        String dominant = dominant(counts);

        // Has the student satisfied this exam already?
        if (satisfied(profile, dominant, maxMinScore.get(dominant))) {
            return null;
        }

        boolean majority = counts.get(dominant) * 2 >= unis.size();
        String reason = (majority ? "Most" : "Some") + " of your shortlisted universities require a "
                + dominant + " score" + scoreSuffix(maxMinScore.get(dominant)) + ".";
        return forExam(dominant, reason);
    }

    /** True when the profile shows this exam taken AND (if a bar is known) at/above the bar. */
    private boolean satisfied(StudentProfile profile, String exam, Integer minScore) {
        if (profile == null) {
            return false;
        }
        String taken = normalizeExam(profile.englishTest());
        if (taken == null || !taken.equals(exam)) {
            return false; // not taken, or taken a different test → prep is relevant
        }
        if (minScore == null) {
            return true; // taken the right test and no bar to clear
        }
        Double score = parseScore(profile.englishTestScore());
        return score != null && score >= minScore;
    }

    private ProductOpportunity forExam(String exam, String reason) {
        return switch (exam) {
            case "IELTS" -> new ProductOpportunity(OpportunityType.IELTS_LIY,
                    "Crack IELTS with Leap", reason, IELTS_LIY_URL, "high");
            case "PTE" -> new ProductOpportunity(OpportunityType.PTE_LIY,
                    "Prep for PTE with Leap", reason, PTE_LIY_URL, "high");
            case "DET" -> new ProductOpportunity(OpportunityType.DET_PREP,
                    "Ace the Duolingo English Test", reason, DET_PREP_URL, "high");
            default -> null;
        };
    }

    private static String scoreSuffix(Integer minScore) {
        return minScore == null ? "" : " of around " + minScore;
    }

    /** Normalise an exam string to IELTS|PTE|DET, or null for NONE/UNKNOWN/blank/other. */
    private static String normalizeExam(String raw) {
        if (raw == null) {
            return null;
        }
        String e = raw.trim().toUpperCase(Locale.ROOT);
        return switch (e) {
            case "IELTS", "PTE", "DET" -> e;
            default -> null; // NONE, UNKNOWN, "", or anything else → not a concrete required exam
        };
    }

    private static String dominant(Map<String, Integer> counts) {
        String best = null;
        int bestCount = -1;
        for (Map.Entry<String, Integer> e : counts.entrySet()) {
            if (e.getValue() > bestCount) {
                bestCount = e.getValue();
                best = e.getKey();
            }
        }
        return best;
    }

    private static Double parseScore(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        // Extract the first number (handles "7.0", "PTE 65", "110").
        StringBuilder num = new StringBuilder();
        boolean seenDot = false;
        for (char c : raw.trim().toCharArray()) {
            if (Character.isDigit(c)) {
                num.append(c);
            } else if (c == '.' && !seenDot && num.length() > 0) {
                num.append(c);
                seenDot = true;
            } else if (num.length() > 0) {
                break;
            }
        }
        if (num.length() == 0) {
            return null;
        }
        try {
            return Double.parseDouble(num.toString());
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    /*
     * #ruleStubs — easy-to-add future rules (kept as documentation so the engine is obviously
     * extensible without touching the public contract):
     *   - EDUCATION_LOAN : profile.budgetLpa below a shortlist's tuition, or HIGH financial concern.
     *   - SCHOLARSHIP    : scholarshipInterest true, or budget tight vs. tuition.
     *   - VISA           : post-offer stage with visa concern.
     *   - ACCOMMODATION  : country chosen + offer stage.
     * Each would add another `out.add(...)` branch in #match.
     */
}
