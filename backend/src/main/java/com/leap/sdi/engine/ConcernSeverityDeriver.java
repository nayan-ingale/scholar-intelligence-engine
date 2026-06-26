package com.leap.sdi.engine;

import com.leap.sdi.common.enums.ConcernLevel;
import com.leap.sdi.dto.engine.DecisionContext;
import com.leap.sdi.dto.llm.StudentProfile;
import com.leap.sdi.entity.StudentInsight;
import com.leap.sdi.entity.University;

import java.util.List;

/**
 * Deterministic CONCERN SEVERITY deriver, PURE — no Spring, no I/O. The engine owns the final
 * severity; the raw AI {@link ConcernLevel} is treated ONLY as "raised?" = (!= null && != NONE).
 * These engine-owned severities replace the raw insight concerns before they feed Readiness /
 * Blocker logic.
 *
 * <pre>
 * PINNED LOGIC (implement EXACTLY — tests assert these):
 *   minTuition = min tuition across shortlistedUniversities (null if none); budget=profile.budgetLpa.
 *   financial : raised && budget!=null && minTuition!=null && budget < minTuition → HIGH
 *               ; raised && scholarshipInterest==true → MEDIUM ; raised → LOW ; else NONE
 *   roi       : raised && (any shortlisted uni rank>35) → MEDIUM ; raised → LOW ; else NONE
 *   visa      : raised → MEDIUM ; else NONE
 *   placement : raised && (any shortlisted uni rank>35) → MEDIUM ; raised → LOW ; else NONE
 *   country   : raised && (profile==null || countryPreference blank) → HIGH ; raised → MEDIUM ; else NONE
 *   courseFit : raised && removedCount>=2 → HIGH ; raised → MEDIUM ; else NONE
 *   "raised" for concern X = insight.getXConcern() != null && != NONE.
 * </pre>
 */
public final class ConcernSeverityDeriver {

    /**
     * Derive the engine-owned concern severities for the given context.
     *
     * @param ctx the assembled engine input
     */
    public Derived derive(DecisionContext ctx) {
        StudentInsight insight = ctx.insight();
        StudentProfile profile = insight != null ? insight.getProfile() : null;

        boolean financialRaised = raised(insight != null ? insight.getFinancialConcern() : null);
        boolean roiRaised = raised(insight != null ? insight.getRoiConcern() : null);
        boolean visaRaised = raised(insight != null ? insight.getVisaConcern() : null);
        boolean placementRaised = raised(insight != null ? insight.getPlacementConcern() : null);
        boolean countryRaised = raised(insight != null ? insight.getCountryConcern() : null);
        boolean courseFitRaised = raised(insight != null ? insight.getCourseFitConcern() : null);

        List<University> shortlist = ctx.shortlistedUniversities();
        Double minTuition = minTuition(shortlist);
        Integer budget = profile != null ? profile.budgetLpa() : null;
        boolean anyRankAbove35 = anyRankAbove35(shortlist);

        Boolean scholarshipInterest = insight != null ? insight.getScholarshipInterest() : null;
        boolean scholarship = Boolean.TRUE.equals(scholarshipInterest);

        // financial
        ConcernLevel financial;
        if (!financialRaised) {
            financial = ConcernLevel.NONE;
        } else if (budget != null && minTuition != null && budget < minTuition) {
            financial = ConcernLevel.HIGH;
        } else if (scholarship) {
            financial = ConcernLevel.MEDIUM;
        } else {
            financial = ConcernLevel.LOW;
        }

        // roi
        ConcernLevel roi;
        if (!roiRaised) {
            roi = ConcernLevel.NONE;
        } else if (anyRankAbove35) {
            roi = ConcernLevel.MEDIUM;
        } else {
            roi = ConcernLevel.LOW;
        }

        // visa
        ConcernLevel visa = visaRaised ? ConcernLevel.MEDIUM : ConcernLevel.NONE;

        // placement
        ConcernLevel placement;
        if (!placementRaised) {
            placement = ConcernLevel.NONE;
        } else if (anyRankAbove35) {
            placement = ConcernLevel.MEDIUM;
        } else {
            placement = ConcernLevel.LOW;
        }

        // country
        ConcernLevel country;
        if (!countryRaised) {
            country = ConcernLevel.NONE;
        } else if (profile == null || isBlank(profile.countryPreference())) {
            country = ConcernLevel.HIGH;
        } else {
            country = ConcernLevel.MEDIUM;
        }

        // courseFit
        ConcernLevel courseFit;
        if (!courseFitRaised) {
            courseFit = ConcernLevel.NONE;
        } else if (ctx.removedCount() >= 2) {
            courseFit = ConcernLevel.HIGH;
        } else {
            courseFit = ConcernLevel.MEDIUM;
        }

        return new Derived(financial, roi, visa, placement, country, courseFit);
    }

    private static boolean raised(ConcernLevel level) {
        return level != null && level != ConcernLevel.NONE;
    }

    private static boolean isBlank(String s) {
        return s == null || s.isBlank();
    }

    private static Double minTuition(List<University> unis) {
        if (unis == null || unis.isEmpty()) {
            return null;
        }
        Double min = null;
        for (University u : unis) {
            if (u == null) {
                continue;
            }
            Double tuition = u.getTuitionLpa();
            if (tuition != null && (min == null || tuition < min)) {
                min = tuition;
            }
        }
        return min;
    }

    private static boolean anyRankAbove35(List<University> unis) {
        if (unis == null) {
            return false;
        }
        for (University u : unis) {
            if (u == null) {
                continue;
            }
            Integer rank = u.getRanking();
            if (rank != null && rank > 35) {
                return true;
            }
        }
        return false;
    }

    /** Engine-owned severities (replace raw AI ConcernLevel before they feed Readiness/Blocker). */
    public record Derived(ConcernLevel financial, ConcernLevel roi, ConcernLevel visa,
                          ConcernLevel placement, ConcernLevel country, ConcernLevel courseFit) {
    }
}
