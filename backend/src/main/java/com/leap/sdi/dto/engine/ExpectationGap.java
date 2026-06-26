package com.leap.sdi.dto.engine;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.leap.sdi.common.enums.MatchLevel;

/**
 * Deterministic verdict on how realistic the student's expectations are vs. reality — computed by
 * {@code ExpectationGapEngine} from the profile against the shortlisted universities (budget vs.
 * tuition, backlogs vs. norms, English-test status vs. requirements). DEMO-MODE intelligence
 * extension; surfaced in the counsellor AI Brief.
 *
 * @param level       HIGH (aligned) | MEDIUM | LOW (unrealistic)
 * @param explanation a counsellor-readable one/two-line rationale
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record ExpectationGap(
        MatchLevel level,
        String explanation
) {
}
