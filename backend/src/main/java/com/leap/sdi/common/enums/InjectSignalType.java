package com.leap.sdi.common.enums;

/**
 * Demo-only inject signal types (the hidden/stretch "watch readiness move live" control).
 * Mirrors the frontend {@code SignalType} union; each value maps in {@code SimulationTx} to a
 * concrete {@link StudentInsight}/typed-signal mutation. Kept distinct from the engine's internal
 * {@link SignalType} (which is the weighted-sum signal vocabulary, not a demo control input).
 */
public enum InjectSignalType {
    FINANCIAL_CONCERN,
    VISA_CONCERN,
    PLACEMENT_CONCERN,
    DISENGAGEMENT,
    DOCUMENT_PENDING,
    HIGH_INTENT
}
