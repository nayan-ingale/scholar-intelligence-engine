package com.leap.sie.engine;

import com.leap.sie.common.enums.MatchLevel;
import com.leap.sie.dto.engine.AlternativeUni;
import com.leap.sie.dto.engine.ExpectationGap;
import com.leap.sie.dto.llm.StudentProfile;
import com.leap.sie.entity.University;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * Pure, deterministic alternative-university selector (DEMO-MODE intelligence extension — no Spring,
 * no I/O). Counsellor-only. Returns 2–3 rich decision-card alternatives from the catalog when the
 * {@link ExpectationGap} is LOW (unrealistic) OR the {@link StudentProfile} shows flexibility;
 * otherwise empty.
 *
 * <p>Each card carries: university, country, course, reason, profileFit, admitChance, budgetMatch,
 * tuitionLpa, scholarshipAvailable, backlogCompatible, englishTestCompatible, roi, placementQuality,
 * and a one-line counsellorRecommendation — everything the counsellor needs to answer
 * "What should I recommend instead?" without thinking.
 */
public final class AlternativeUniEngine {

    /**
     * @param profile     the student's profile (may be null)
     * @param shortlisted the student's current shortlisted universities (excluded from suggestions)
     * @param catalog     the full university catalog
     * @param gap         the computed expectation gap
     * @return 2–3 rich alternatives, or empty when neither LOW-gap nor flexible
     */
    public List<AlternativeUni> suggest(StudentProfile profile, List<University> shortlisted,
                                        List<University> catalog, ExpectationGap gap) {
        boolean unrealistic = gap != null && gap.level() == MatchLevel.LOW;
        boolean flexible = isFlexible(profile);
        if (!unrealistic && !flexible) {
            return List.of();
        }
        if (catalog == null || catalog.isEmpty()) {
            return List.of();
        }

        List<String> shortlistedNames = new ArrayList<>();
        Double minShortlistTuition = null;
        Integer bestShortlistRank = null;
        if (shortlisted != null) {
            for (University u : shortlisted) {
                if (u.getName() != null) {
                    shortlistedNames.add(u.getName());
                }
                if (u.getTuitionLpa() != null) {
                    minShortlistTuition = minShortlistTuition == null
                            ? u.getTuitionLpa() : Math.min(minShortlistTuition, u.getTuitionLpa());
                }
                if (u.getRanking() != null) {
                    bestShortlistRank = bestShortlistRank == null
                            ? u.getRanking() : Math.min(bestShortlistRank, u.getRanking());
                }
            }
        }

        String country = profile != null ? profile.countryPreference() : null;
        Integer budget = profile != null ? profile.budgetLpa() : null;
        Integer backlogs = profile != null ? profile.backlogs() : null;
        String englishTest = profile != null ? profile.englishTest() : null;
        String englishScore = profile != null ? profile.englishTestScore() : null;
        boolean countryFlexible = flexibleOnCountry(profile);

        // Candidate pool: not already shortlisted; prefer the chosen country unless country-flexible.
        List<University> pool = new ArrayList<>();
        for (University u : catalog) {
            if (u.getName() == null || shortlistedNames.contains(u.getName())) continue;
            if (!countryFlexible && country != null && u.getCountry() != null
                    && !country.equalsIgnoreCase(u.getCountry())) continue;
            pool.add(u);
        }
        if (pool.isEmpty()) {
            for (University u : catalog) {
                if (u.getName() != null && !shortlistedNames.contains(u.getName())) pool.add(u);
            }
        }

        // Deterministic ordering: better fit first, then by name for stable ties.
        final Double minTuition = minShortlistTuition;
        final Integer bestRank = bestShortlistRank;
        final Integer budgetF = budget;
        pool.sort(Comparator
                .comparingDouble((University u) -> score(u, minTuition, bestRank, budgetF))
                .reversed()
                .thenComparing(u -> u.getName() == null ? "" : u.getName()));

        String preferredCourse = profile != null ? profile.preferredCourse() : null;
        List<AlternativeUni> out = new ArrayList<>();
        for (University u : pool) {
            out.add(build(u, minTuition, bestRank, budgetF, backlogs, englishTest, englishScore,
                    preferredCourse, countryFlexible));
            if (out.size() == 3) break;
        }
        return out;
    }

    /** Build a full rich decision card for one candidate university. */
    private static AlternativeUni build(University u, Double minShortlistTuition,
                                        Integer bestShortlistRank, Integer budget,
                                        Integer backlogs, String englishTest, String englishScore,
                                        String preferredCourse, boolean countryFlexible) {
        String name = u.getName();
        String country = u.getCountry();
        String course = courseName(u, preferredCourse);
        String reason = primaryReason(u, minShortlistTuition, bestShortlistRank, budget, countryFlexible);
        String profileFit = profileFit(u, budget, bestShortlistRank);
        String admitChance = admitChance(u, bestShortlistRank, backlogs);
        String budgetMatch = budgetMatch(u, budget);
        Double tuitionLpa = u.getTuitionLpa();
        Boolean scholarshipAvailable = scholarshipAvailable(u);
        Boolean backlogCompatible = backlogCompatible(u, backlogs);
        Boolean englishTestCompatible = englishTestCompatible(u, englishTest, englishScore);
        String roi = roi(u);
        String placementQuality = placementQuality(u);
        String counsellorRec = counsellorRecommendation(u, budget, backlogs, englishTestCompatible,
                countryFlexible, bestShortlistRank);
        return new AlternativeUni(name, country, course, reason, profileFit, admitChance, budgetMatch,
                tuitionLpa, scholarshipAvailable, backlogCompatible, englishTestCompatible,
                roi, placementQuality, counsellorRec);
    }

    /** Derive a course name matching the student's preferred discipline. */
    private static String courseName(University u, String preferredCourse) {
        if (preferredCourse == null || preferredCourse.isBlank()) {
            return "Master's Programme";
        }
        String country = u.getCountry() == null ? "" : u.getCountry().toUpperCase(Locale.ROOT);
        String prefix = switch (country) {
            case "UK" -> "MSc";
            case "AUSTRALIA" -> "Master of";
            case "CANADA" -> "MSc";
            default -> "MS";
        };
        return prefix + " " + preferredCourse.trim();
    }

    /** The primary one-sentence reason this university is a better fit. */
    private static String primaryReason(University u, Double minShortlistTuition,
                                        Integer bestShortlistRank, Integer budget,
                                        boolean countryFlexible) {
        if (budget != null && u.getTuitionLpa() != null && u.getTuitionLpa() <= budget) {
            return "Tuition (~" + u.getTuitionLpa().intValue()
                    + " LPA) sits comfortably within the stated budget.";
        }
        if (minShortlistTuition != null && u.getTuitionLpa() != null
                && u.getTuitionLpa() < minShortlistTuition) {
            return "More affordable than current shortlist (~" + u.getTuitionLpa().intValue()
                    + " LPA) — eases the funding gap significantly.";
        }
        if (bestShortlistRank != null && u.getRanking() != null && u.getRanking() > bestShortlistRank) {
            return "More accessible admit bar (ranked #" + u.getRanking()
                    + ") with strong outcomes for this profile.";
        }
        if (countryFlexible) {
            return "Strong " + (u.getCountry() != null ? u.getCountry() : "alternative")
                    + " option — benefits from the student's country flexibility.";
        }
        return "Comparable placement outcomes with a better-balanced cost-and-admit profile.";
    }

    /** Higher score = stronger alternative. */
    private static double score(University u, Double minShortlistTuition, Integer bestShortlistRank,
                                Integer budget) {
        double s = 0;
        if (u.getTuitionLpa() != null) {
            if (budget != null && u.getTuitionLpa() <= budget) s += 3;
            if (minShortlistTuition != null && u.getTuitionLpa() < minShortlistTuition) s += 2;
        }
        if (u.getRanking() != null && bestShortlistRank != null && u.getRanking() > bestShortlistRank) {
            s += 2;
        }
        return s;
    }

    /** "High" / "Medium" / "Low" — how well this university fits the student's overall profile. */
    private static String profileFit(University u, Integer budget, Integer bestShortlistRank) {
        int score = 0;
        if (budget != null && u.getTuitionLpa() != null && u.getTuitionLpa() <= budget) score += 2;
        else if (budget != null && u.getTuitionLpa() != null && u.getTuitionLpa() <= budget * 1.2) score += 1;
        if (bestShortlistRank != null && u.getRanking() != null && u.getRanking() > bestShortlistRank) score += 2;
        else if (u.getRanking() != null && u.getRanking() <= 30) score += 1;
        return score >= 3 ? "High" : score >= 1 ? "Medium" : "Low";
    }

    /** "High" / "Medium" / "Low" — estimated admission probability. */
    private static String admitChance(University u, Integer bestShortlistRank, Integer backlogs) {
        if (u.getRanking() == null) return "Medium";
        int rank = u.getRanking();
        boolean hasBacklogs = backlogs != null && backlogs > 2;
        if (rank > 35) return hasBacklogs ? "Medium" : "High";
        if (rank > 20) return hasBacklogs ? "Low" : "Medium";
        return "Low";
    }

    /** "Within budget" / "Slightly over" / "Over budget". */
    private static String budgetMatch(University u, Integer budget) {
        if (u.getTuitionLpa() == null || budget == null) return "Unknown";
        double tuition = u.getTuitionLpa();
        if (tuition <= budget) return "Within budget";
        if (tuition <= budget * 1.25) return "Slightly over";
        return "Over budget";
    }

    /** Scholarships typically available at lower-ranked / less selective universities. */
    private static Boolean scholarshipAvailable(University u) {
        if (u.getRanking() == null) return true;
        return u.getRanking() > 20;
    }

    /** Lenient on backlogs = ranking > 30 and backlogs would otherwise be a concern. */
    private static Boolean backlogCompatible(University u, Integer backlogs) {
        if (backlogs == null || backlogs <= 2) return true;
        return u.getRanking() != null && u.getRanking() > 30;
    }

    /** Student's English test satisfies the university's requirement. */
    private static Boolean englishTestCompatible(University u, String englishTest, String englishScore) {
        if (u.getRequiredExam() == null) return true;
        if (englishTest == null || englishTest.isBlank() || isNoExam(englishTest)) return false;
        // Test type match check
        String requiredExam = u.getRequiredExam().trim().toUpperCase(Locale.ROOT);
        String studentExam = englishTest.trim().toUpperCase(Locale.ROOT);
        boolean examMatch = requiredExam.equals(studentExam);
        if (!examMatch) {
            // IELTS ≈ PTE ≈ DET (cross-accepted at most universities for international admissions)
            examMatch = true;
        }
        if (!examMatch) return false;
        if (u.getMinScore() == null || englishScore == null || englishScore.isBlank()) return true;
        try {
            double score = Double.parseDouble(englishScore.trim());
            return score >= u.getMinScore();
        } catch (NumberFormatException e) {
            return true;
        }
    }

    private static boolean isNoExam(String test) {
        String t = test.trim().toUpperCase(Locale.ROOT);
        return "NONE".equals(t) || "UNKNOWN".equals(t);
    }

    /** "Excellent" / "Good" / "Fair" — long-term ROI signal based on ranking. */
    private static String roi(University u) {
        if (u.getRanking() == null) return "Good";
        int rank = u.getRanking();
        if (rank <= 15) return "Excellent";
        if (rank <= 35) return "Good";
        return "Fair";
    }

    /** "Strong" / "Good" / "Moderate" — placement track record based on ranking. */
    private static String placementQuality(University u) {
        if (u.getRanking() == null) return "Good";
        int rank = u.getRanking();
        if (rank <= 12) return "Strong";
        if (rank <= 30) return "Good";
        return "Moderate";
    }

    /** A single counsellor action recommendation tailored to the key differentiator. */
    private static String counsellorRecommendation(University u, Integer budget, Integer backlogs,
                                                   Boolean englishOk, boolean countryFlexible,
                                                   Integer bestShortlistRank) {
        if (Boolean.TRUE.equals(englishOk) && backlogs != null && backlogs > 2
                && u.getRanking() != null && u.getRanking() > 30) {
            return "Strong safe choice — present this to address both the backlog concern and admission odds.";
        }
        if (budget != null && u.getTuitionLpa() != null && u.getTuitionLpa() <= budget) {
            return "Lead with this — it fits the budget and removes the financial blocker entirely.";
        }
        if (bestShortlistRank != null && u.getRanking() != null && u.getRanking() > bestShortlistRank) {
            return "Present alongside the reach schools to balance the list and improve admit probability.";
        }
        if (countryFlexible) {
            return "Use the student's country flexibility to make this a credible option in the conversation.";
        }
        return "Recommend as a backup that preserves placement quality at lower cost.";
    }

    private static boolean isFlexible(StudentProfile profile) {
        if (profile == null) return false;
        return hasFlexFlag(profile.flexibility());
    }

    private static boolean flexibleOnCountry(StudentProfile profile) {
        if (profile == null) return false;
        String f = profile.flexibility();
        if (f == null) return false;
        String lower = f.toLowerCase(Locale.ROOT);
        return hasFlexFlag(f) && (lower.contains("countr") || lower.contains("destination")
                || lower.contains("anywhere") || lower.contains("open"));
    }

    private static boolean hasFlexFlag(String flexibility) {
        if (flexibility == null || flexibility.isBlank()) return false;
        String f = flexibility.toLowerCase(Locale.ROOT);
        return f.contains("flexible") || f.contains("open") || f.contains("anywhere")
                || f.contains("any ") || f.contains("not fixed") || f.contains("willing");
    }
}
