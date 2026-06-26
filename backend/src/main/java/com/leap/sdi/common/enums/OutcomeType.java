package com.leap.sdi.common.enums;

/**
 * Outcome of a counsellor interaction, fed back into the learning loop to nudge
 * signal weights. Only {@code BLOCKER_CONFIRMED} (→ up) and {@code BLOCKER_WRONG} (→ down)
 * move weights; the remaining values are neutral (no weight change).
 *
 * <p>Canonical wire set mirrors the frontend {@code OutcomeType} union.
 */
public enum OutcomeType {
    BLOCKER_CONFIRMED,
    BLOCKER_WRONG,
    BOOKED,
    PAID,
    DROPPED,
    NO_RESPONSE,
    RESCHEDULED
}
