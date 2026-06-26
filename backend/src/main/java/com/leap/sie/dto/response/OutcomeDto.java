package com.leap.sie.dto.response;

import com.leap.sie.common.enums.OutcomeType;

import java.time.Instant;

/** A previously-recorded outcome shown on the student detail / learning loop. */
public record OutcomeDto(
        String id,
        OutcomeType type,
        String note,
        Instant at
) {
}
