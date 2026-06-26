package com.leap.sie.dto.engine;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * A rich counsellor-only alternative university decision card (DEMO-MODE intelligence extension).
 * Deterministically selected from the catalog by {@code AlternativeUniEngine} when the
 * {@code ExpectationGap} is LOW OR the profile shows flexibility. Surfaced in the counsellor
 * AI Brief only — never to the student.
 *
 * @param name                     university name
 * @param country                  country of the university
 * @param course                   best-match course for this student
 * @param reason                   why it's a better fit (primary signal)
 * @param profileFit               "High" / "Medium" / "Low" — overall profile alignment
 * @param admitChance              "High" / "Medium" / "Low" — estimated admit probability
 * @param budgetMatch              "Within budget" / "Slightly over" / "Over budget"
 * @param tuitionLpa               indicative annual tuition in LPA
 * @param scholarshipAvailable     whether scholarships are typically available
 * @param backlogCompatible        whether the university is known to be lenient on backlogs
 * @param englishTestCompatible    whether the student's English test qualifies
 * @param roi                      "Excellent" / "Good" / "Fair" — long-term placement ROI
 * @param placementQuality         "Strong" / "Good" / "Moderate" — placement track record
 * @param counsellorRecommendation one-line counsellor action recommendation
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record AlternativeUni(
        String name,
        String country,
        String course,
        String reason,
        String profileFit,
        String admitChance,
        String budgetMatch,
        Double tuitionLpa,
        Boolean scholarshipAvailable,
        Boolean backlogCompatible,
        Boolean englishTestCompatible,
        String roi,
        String placementQuality,
        String counsellorRecommendation
) {
}
