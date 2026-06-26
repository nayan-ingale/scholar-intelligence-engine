package com.leap.sdi.dto.request;

import com.leap.sdi.common.enums.OutcomeType;
import jakarta.validation.constraints.NotNull;

/** Record an outcome (LLD §9): {OutcomeType type, String note}. */
public record OutcomeRequest(
        @NotNull OutcomeType type,
        String note
) {
}
