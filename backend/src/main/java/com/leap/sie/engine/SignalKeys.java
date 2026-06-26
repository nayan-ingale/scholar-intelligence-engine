package com.leap.sie.engine;

/**
 * Canonical weight keys for the deterministic engine's weighted sum (LLD §12).
 *
 * <p>These strings are the single source of truth shared by three places that must agree:
 * the {@code SignalWeight} seed rows, the {@code DecisionService} that loads them into the
 * {@code Map<String,Double>}, and {@link ReadinessScorer} that reads them. Keeping them here
 * (not a magic string per call-site) honours the "no magic strings repeated across files" rule.
 *
 * <p>v1 funnel signals + v2 conversation/exploration signals. Mirrors {@code SignalType} names
 * where they overlap, but the engine treats them as opaque map keys (it stays I/O-free).
 */
public final class SignalKeys {

    private SignalKeys() {
    }

    // --- v1 typed funnel signals ---
    public static final String STAGE = "STAGE";
    public static final String PAYMENT = "PAYMENT";
    public static final String SHORTLIST_FEEDBACK = "SHORTLIST_FEEDBACK";
    public static final String BOOKING = "BOOKING";
    public static final String ATTENDANCE = "ATTENDANCE";
    public static final String SHORTLIST = "SHORTLIST";
    public static final String LIKE = "LIKE";
    public static final String DOCS = "DOCS";
    public static final String FINANCING = "FINANCING";

    // --- v2 conversation / exploration signals ---
    public static final String CHAT_ENGAGEMENT = "CHAT_ENGAGEMENT";
    public static final String EXPLORATION_DEPTH = "EXPLORATION_DEPTH";
    public static final String STATED_INTENT = "STATED_INTENT";
    public static final String TRUST = "TRUST";

    /** A safe default weight when a key is absent from the loaded map. */
    public static final double DEFAULT_WEIGHT = 5.0;
}
