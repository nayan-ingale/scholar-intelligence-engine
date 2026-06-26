package com.leap.sie.dto.engine;

/** One line of the readiness breakdown (LLD §9): {signal, points}. Rendered in the UI. */
public record SignalContribution(
        String signal,
        int points
) {
}
