package com.leap.sie.common.enums;

/**
 * Advisor's confidence in its own answer. HIGH if answerable from available info;
 * LOW if profile-specific / needs a human. Drives the counsellor recommendation.
 */
public enum AnswerConfidence {
    HIGH,
    MEDIUM,
    LOW
}
