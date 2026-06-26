package com.leap.sdi.service;

import com.leap.sdi.dto.engine.AlternativeUni;
import com.leap.sdi.dto.engine.ExpectationGap;
import com.leap.sdi.dto.engine.ProductOpportunity;
import com.leap.sdi.dto.llm.StudentProfile;
import com.leap.sdi.engine.AlternativeUniEngine;
import com.leap.sdi.engine.ExpectationGapEngine;
import com.leap.sdi.engine.OpportunityEngine;
import com.leap.sdi.entity.LikedCourse;
import com.leap.sdi.entity.ShortlistCollege;
import com.leap.sdi.entity.Student;
import com.leap.sdi.entity.University;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Pure orchestration of the DEMO-MODE intelligence engines (no Spring, no I/O — call inside a read
 * tx so the student's lazy collections are initialised). Resolves a student's shortlisted/target
 * {@link University} list (from shortlist + liked courses, falling back to the country-matched
 * catalog when the student hasn't shortlisted), then runs the three pure engines:
 * {@link OpportunityEngine}, {@link ExpectationGapEngine}, {@link AlternativeUniEngine}.
 *
 * <p>The {@code OpportunityEngine} matches against the student's <em>target</em> universities; the
 * gap + alternatives use the same target set (the alternatives draw from the full catalog excluding
 * those). Everything is deterministic.
 */
public final class IntelligenceInputs {

    private static final OpportunityEngine OPPORTUNITIES = new OpportunityEngine();
    private static final ExpectationGapEngine EXPECTATION = new ExpectationGapEngine();
    private static final AlternativeUniEngine ALTERNATIVES = new AlternativeUniEngine();

    private IntelligenceInputs() {
    }

    /** The deterministic intelligence bundle for one student. */
    public record Bundle(
            List<University> targetUniversities,
            List<ProductOpportunity> opportunities,
            ExpectationGap expectationGap,
            List<AlternativeUni> alternativeUniversities
    ) {
    }

    /**
     * @param student loaded with shortlist + likedCourses (read tx)
     * @param profile the student's extracted profile (may be null)
     * @param catalog the full university catalog
     */
    public static Bundle compute(Student student, StudentProfile profile, List<University> catalog) {
        List<University> targets = targetUniversities(student, profile, catalog);
        List<ProductOpportunity> opportunities = OPPORTUNITIES.match(profile, targets);
        ExpectationGap gap = EXPECTATION.evaluate(profile, targets);
        List<AlternativeUni> alternatives = ALTERNATIVES.suggest(profile, targets, catalog, gap);
        return new Bundle(targets, opportunities, gap, alternatives);
    }

    /**
     * Resolve the student's shortlisted (non-removed) + liked universities (deduped, in order).
     * Falls back to the country-matched catalog slice when the student has none yet, so the
     * opportunity/gap logic still has reality to compare against.
     */
    static List<University> targetUniversities(Student student, StudentProfile profile,
                                               List<University> catalog) {
        Map<String, University> byId = new LinkedHashMap<>();
        if (student != null) {
            for (ShortlistCollege sc : safe(student.getShortlist())) {
                if (!sc.isRemoved() && sc.getCourse() != null && sc.getCourse().getUniversity() != null) {
                    University u = sc.getCourse().getUniversity();
                    byId.putIfAbsent(u.getId(), u);
                }
            }
            for (LikedCourse lc : safeLiked(student.getLikedCourses())) {
                if (lc.getCourse() != null && lc.getCourse().getUniversity() != null) {
                    University u = lc.getCourse().getUniversity();
                    byId.putIfAbsent(u.getId(), u);
                }
            }
        }
        if (!byId.isEmpty()) {
            return new ArrayList<>(byId.values());
        }

        // Fallback: catalog slice in the student's preferred/target country.
        String country = preferredCountry(student, profile);
        List<University> fallback = new ArrayList<>();
        if (catalog != null && country != null) {
            for (University u : catalog) {
                if (country.equalsIgnoreCase(u.getCountry())) {
                    fallback.add(u);
                }
                if (fallback.size() == 5) {
                    break;
                }
            }
        }
        return fallback;
    }

    private static String preferredCountry(Student student, StudentProfile profile) {
        if (profile != null && profile.countryPreference() != null && !profile.countryPreference().isBlank()) {
            return profile.countryPreference();
        }
        if (student != null && student.getTargetCountry() != null && !student.getTargetCountry().isBlank()) {
            return student.getTargetCountry();
        }
        if (student != null && student.getInsight() != null
                && student.getInsight().getSelectedCountry() != null) {
            return student.getInsight().getSelectedCountry();
        }
        return null;
    }

    private static List<ShortlistCollege> safe(List<ShortlistCollege> list) {
        return list == null ? List.of() : list;
    }

    private static List<LikedCourse> safeLiked(List<LikedCourse> list) {
        return list == null ? List.of() : list;
    }

    // Reserved for future country-normalisation if needed.
    @SuppressWarnings("unused")
    private static String norm(String s) {
        return s == null ? null : s.trim().toUpperCase(Locale.ROOT);
    }
}
