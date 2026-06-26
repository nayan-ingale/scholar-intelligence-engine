package com.leap.sie.dto.response;

import com.leap.sie.common.enums.BlockerType;
import com.leap.sie.common.enums.Owner;
import com.leap.sie.common.enums.ReadinessBand;

/** Lightweight decision row for the counsellor brief queue (LLD §9). */
public record DecisionSummary(
        String studentId,
        String studentName,
        int readiness,
        ReadinessBand band,
        BlockerType primaryBlocker,
        Owner recommendedOwner,
        String nextBestAction
) {
}
