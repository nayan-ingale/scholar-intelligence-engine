package com.leap.sdi.common.enums;

/**
 * Funnel stage of a student's journey. Ordered earliest → latest; the journey
 * generator drives an archetype to its drop-off stage.
 */
public enum Stage {
    EXPLORING,
    SHORTLISTING,
    COUNSELLING,
    APPLICATION,
    ADMITS,
    FINANCING,
    VISA,
    PRE_DEPARTURE,
    ENROLLED,
    DROPPED
}
