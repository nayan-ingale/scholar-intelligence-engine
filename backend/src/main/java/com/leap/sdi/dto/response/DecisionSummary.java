package com.leap.sdi.dto.response;

import com.leap.sdi.common.enums.BlockerType;
import com.leap.sdi.common.enums.Owner;
import com.leap.sdi.common.enums.ReadinessBand;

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
