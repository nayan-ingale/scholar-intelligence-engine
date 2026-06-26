package com.leap.sdi.common.enums;

/**
 * Typed signals that feed the deterministic engine's weighted sum (LLD §12).
 * v1 funnel signals + v2 conversation/exploration signals. Also used by the
 * demo inject control to synthesise a signal.
 */
public enum SignalType {
    // v1 typed funnel signals
    STAGE,
    PAYMENT,
    SHORTLIST_FEEDBACK,
    BOOKING,
    ATTENDANCE,
    SHORTLIST,
    LIKE,
    DOCS,
    FINANCING,
    // v2 conversation / exploration signals
    CHAT_ENGAGEMENT,
    EXPLORATION_DEPTH,
    STATED_INTENT,
    TRUST
}
