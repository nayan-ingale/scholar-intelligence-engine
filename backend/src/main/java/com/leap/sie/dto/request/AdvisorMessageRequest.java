package com.leap.sie.dto.request;

import jakarta.validation.constraints.NotBlank;

/** A student's message to the AI advisor. */
public record AdvisorMessageRequest(
        @NotBlank String text
) {
}
