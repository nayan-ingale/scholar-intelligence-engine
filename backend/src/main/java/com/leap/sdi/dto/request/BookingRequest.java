package com.leap.sdi.dto.request;

import jakarta.validation.constraints.NotNull;

import java.time.Instant;

/** Book a counsellor (LLD §9): {Instant slot, String type}. */
public record BookingRequest(
        @NotNull Instant slot,
        String type
) {
}
