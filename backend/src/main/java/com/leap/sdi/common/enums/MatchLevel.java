package com.leap.sdi.common.enums;

/**
 * How realistic the student's expectations are vs. reality (budget, backlogs, English-test status
 * against their shortlisted universities) — the {@code ExpectationGap} verdict (DEMO-MODE
 * intelligence extension). HIGH = well-aligned, LOW = unrealistic (triggers alternatives in the
 * counsellor AI Brief).
 */
public enum MatchLevel {
    HIGH,
    MEDIUM,
    LOW
}
