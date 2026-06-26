package com.leap.sie.dto.request;

import com.leap.sie.common.enums.InjectSignalType;
import jakarta.validation.constraints.NotNull;

/**
 * Demo inject control (LLD §9): synthesise a signal for a student. {@code signalType} uses the
 * demo-facing {@link InjectSignalType} set (mirrors the frontend {@code SignalType} union),
 * mapped to a concrete signal mutation in {@code SimulationTx}.
 */
public record InjectRequest(
        @NotNull String studentId,
        @NotNull InjectSignalType signalType
) {
}
