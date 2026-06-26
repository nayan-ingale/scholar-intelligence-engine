package com.leap.sdi.engine;

import com.leap.sdi.dto.engine.DecisionContext;
import com.leap.sdi.dto.engine.SignalContribution;
import com.leap.sdi.dto.llm.StudentProfile;
import com.leap.sdi.entity.University;

import java.util.ArrayList;
import java.util.List;

/**
 * Deterministic PROFILE FIT score (0–100), PURE — no Spring, no I/O. Student vs their
 * shortlisted universities. The engine owns the number; AI never free-picks it. Clamp 0..100,
 * round to int.
 *
 * <pre>
 * PINNED LOGIC (implement EXACTLY — tests assert these):
 *   If shortlistedUniversities empty OR profile null/empty:
 *     return 0 with single contribution ("No shortlist yet — fit not assessable", 0).
 *   Else: per-university fit (0..100) for each shortlisted uni, AVERAGE across them, round.
 *   Per-uni fit = weighted sum (each component 0..100 * weight; weights sum to 1.0):
 *     budget match (0.30): tuition<=budget→100 ; tuition<=budget*1.25→60 ; else 20
 *                          (budget=profile.budgetLpa; if budget null→neutral 60)
 *     academic fit (0.25): parse cgpa from profile.percentageOrCgpa (strip non-numeric;
 *                          '%' → treat /10 as pct, else cgpa on 10 scale). rank=uni.getRanking().
 *                          cgpa>=8 (or pct>=80) → rank<=20→100, else 90.
 *                          cgpa>=6.5 → rank<=20→60, rank<=40→85, else 90.
 *                          cgpa<6.5 → rank<=20→30, else 70. unparseable → neutral 60.
 *     backlogs (0.15):     backlogs null or <=2 → 100 ; else (rank!=null && rank>30 → 70 ; else 35)
 *     english (0.15):      compatible→100 else 45. compatible = requiredExam==null OR
 *                          (englishTest present AND not NONE/UNKNOWN; if minScore & numeric
 *                          score present require score>=minScore, else true)
 *     country (0.10):      uni.country eqIgnoreCase profile.countryPreference → 100 ;
 *                          flexible(profile.flexibility contains flexible/open/anywhere) → 70 ; else 45
 *   Emit ONE line per averaged component ("Budget alignment", "Academic match",
 *   "Backlog compatibility", "English test fit", "Country match") scaled to its weight
 *   (so the lines sum to the final score).
 * </pre>
 */
public final class ProfileFitScorer {

    /**
     * Compute the 0–100 profile-fit score and its per-component breakdown.
     *
     * @param ctx the assembled engine input
     */
    public Scored score(DecisionContext ctx) {
        List<University> unis = ctx.shortlistedUniversities();
        StudentProfile profile = ctx.insight() == null ? null : ctx.insight().getProfile();

        if (unis == null || unis.isEmpty() || isProfileEmpty(profile)) {
            List<SignalContribution> single = new ArrayList<>();
            single.add(new SignalContribution("No shortlist yet — fit not assessable", 0));
            return new Scored(0, single);
        }

        int n = unis.size();
        double budgetSum = 0, academicSum = 0, backlogsSum = 0, englishSum = 0, countrySum = 0;
        for (University uni : unis) {
            budgetSum += budgetComponent(uni, profile);
            academicSum += academicComponent(uni, profile);
            backlogsSum += backlogsComponent(uni, profile);
            englishSum += englishComponent(uni, profile);
            countrySum += countryComponent(uni, profile);
        }

        // Average each component across the shortlist, then scale to its weight.
        double budgetLine = (budgetSum / n) * 0.30;
        double academicLine = (academicSum / n) * 0.25;
        double backlogsLine = (backlogsSum / n) * 0.15;
        double englishLine = (englishSum / n) * 0.15;
        double countryLine = (countrySum / n) * 0.10;

        List<SignalContribution> contributions = new ArrayList<>();
        addLine(contributions, "Budget alignment", budgetLine);
        addLine(contributions, "Academic match", academicLine);
        addLine(contributions, "Backlog compatibility", backlogsLine);
        addLine(contributions, "English test fit", englishLine);
        addLine(contributions, "Country match", countryLine);

        int total = contributions.stream().mapToInt(SignalContribution::points).sum();
        if (total < 0) {
            total = 0;
        }
        if (total > 100) {
            total = 100;
        }
        return new Scored(total, contributions);
    }

    private static void addLine(List<SignalContribution> out, String label, double points) {
        int p = (int) Math.round(points);
        if (p != 0) {
            out.add(new SignalContribution(label, p));
        }
    }

    /** Profile counts as empty when null or every field is null/blank. */
    private static boolean isProfileEmpty(StudentProfile p) {
        if (p == null) {
            return true;
        }
        return p.graduationYear() == null
                && isBlank(p.degree())
                && isBlank(p.percentageOrCgpa())
                && p.backlogs() == null
                && p.educationGapYears() == null
                && p.budgetLpa() == null
                && isBlank(p.countryPreference())
                && isBlank(p.preferredCourse())
                && isBlank(p.intake())
                && isBlank(p.careerGoal())
                && isBlank(p.motivation())
                && isBlank(p.englishTest())
                && isBlank(p.englishTestScore())
                && isBlank(p.flexibility())
                && isBlank(p.dreamUniversity());
    }

    // budget match (0.30): tuition<=budget→100 ; tuition<=budget*1.25→60 ; else 20 ; budget null→neutral 60
    private static double budgetComponent(University uni, StudentProfile p) {
        Integer budget = p.budgetLpa();
        if (budget == null) {
            return 60;
        }
        Double tuition = uni.getTuitionLpa();
        if (tuition == null) {
            return 60;
        }
        if (tuition <= budget) {
            return 100;
        }
        if (tuition <= budget * 1.25) {
            return 60;
        }
        return 20;
    }

    // academic fit (0.25): see rubric. unparseable → neutral 60.
    private static double academicComponent(University uni, StudentProfile p) {
        ParsedAcademic acad = parseAcademic(p.percentageOrCgpa());
        if (acad == null) {
            return 60;
        }
        Integer rank = uni.getRanking();
        boolean topTier = acad.cgpa >= 8.0;            // cgpa>=8 (or pct>=80, already normalised to cgpa scale)
        boolean midTier = acad.cgpa >= 6.5;
        if (topTier) {
            return (rank != null && rank <= 20) ? 100 : 90;
        }
        if (midTier) {
            if (rank != null && rank <= 20) {
                return 60;
            }
            if (rank != null && rank <= 40) {
                return 85;
            }
            return 90;
        }
        // cgpa < 6.5
        return (rank != null && rank <= 20) ? 30 : 70;
    }

    // backlogs (0.15): null or <=2 → 100 ; else (rank!=null && rank>30 → 70 ; else 35)
    private static double backlogsComponent(University uni, StudentProfile p) {
        Integer backlogs = p.backlogs();
        if (backlogs == null || backlogs <= 2) {
            return 100;
        }
        Integer rank = uni.getRanking();
        return (rank != null && rank > 30) ? 70 : 35;
    }

    // english (0.15): compatible→100 else 45.
    private static double englishComponent(University uni, StudentProfile p) {
        String requiredExam = uni.getRequiredExam();
        if (requiredExam == null) {
            return 100;
        }
        String test = p.englishTest();
        if (isBlank(test)) {
            return 45;
        }
        String t = test.trim().toUpperCase();
        if (t.equals("NONE") || t.equals("UNKNOWN")) {
            return 45;
        }
        // englishTest present and meaningful. If minScore and a numeric score are present, require score>=minScore.
        Integer minScore = uni.getMinScore();
        Double score = parseDouble(p.englishTestScore());
        if (minScore != null && score != null) {
            return score >= minScore ? 100 : 45;
        }
        return 100;
    }

    // country (0.10): match→100 ; flexible→70 ; else 45
    private static double countryComponent(University uni, StudentProfile p) {
        String uniCountry = uni.getCountry();
        String pref = p.countryPreference();
        if (uniCountry != null && pref != null && uniCountry.equalsIgnoreCase(pref.trim())) {
            return 100;
        }
        String flex = p.flexibility();
        if (flex != null) {
            String f = flex.toLowerCase();
            if (f.contains("flexible") || f.contains("open") || f.contains("anywhere")) {
                return 70;
            }
        }
        return 45;
    }

    /** Parsed academic score normalised to a 0..10 CGPA scale. */
    private record ParsedAcademic(double cgpa) {
    }

    /**
     * Parse percentage/CGPA from a free-form string. If it contains '%', treat the number as a
     * percentage and normalise to /10 (e.g. 80% → 8.0). Otherwise treat as a CGPA on a 10-point
     * scale. Returns null when no numeric value is parseable.
     */
    private static ParsedAcademic parseAcademic(String raw) {
        if (isBlank(raw)) {
            return null;
        }
        boolean isPercent = raw.contains("%");
        Double num = parseDouble(raw);
        if (num == null) {
            return null;
        }
        double cgpa = isPercent ? (num / 10.0) : num;
        return new ParsedAcademic(cgpa);
    }

    /** Strip non-numeric chars (keep digits and one decimal point) and parse, else null. */
    private static Double parseDouble(String raw) {
        if (isBlank(raw)) {
            return null;
        }
        StringBuilder sb = new StringBuilder();
        boolean dotSeen = false;
        for (char c : raw.toCharArray()) {
            if (c >= '0' && c <= '9') {
                sb.append(c);
            } else if (c == '.' && !dotSeen) {
                dotSeen = true;
                sb.append(c);
            }
        }
        if (sb.length() == 0 || sb.toString().equals(".")) {
            return null;
        }
        try {
            return Double.parseDouble(sb.toString());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static boolean isBlank(String s) {
        return s == null || s.isBlank();
    }

    /** Scorer output: the number and the visible breakdown. */
    public record Scored(int profileFit, List<SignalContribution> contributions) {
    }
}
