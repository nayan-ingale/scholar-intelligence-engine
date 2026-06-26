package com.leap.sie.common.enums;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

/**
 * Level of a conversation-derived concern (financial / ROI / visa / placement /
 * country / course-fit), extracted from the chat into StudentInsight.
 *
 * <p>Wire contract: {@code MEDIUM} serialises as {@code "MED"} to match the frontend
 * {@code ConcernLevel} union ({@code NONE|LOW|MED|HIGH}). Deserialisation is lenient — the
 * AI gateway model (Qwen) naturally emits {@code "MEDIUM"}/{@code "MODERATE"} and arbitrary
 * casing, so we accept those variants too. An unrecognised value maps to {@code null}
 * (treated as "no concern") so one odd token never fails the whole AdvisorTurnResult parse.
 */
public enum ConcernLevel {
    NONE,
    LOW,
    MEDIUM,
    HIGH;

    /** OUT: keep the FE-facing "MED" spelling for MEDIUM; everything else is its own name. */
    @JsonValue
    public String toJson() {
        return this == MEDIUM ? "MED" : name();
    }

    /** IN: lenient, case-insensitive, accepts model variants. Unknown → null. */
    @JsonCreator
    public static ConcernLevel fromJson(String v) {
        if (v == null || v.isBlank()) {
            return null;
        }
        return switch (v.trim().toUpperCase()) {
            case "NONE", "NIL", "NA" -> NONE;
            case "LOW", "MINOR", "SLIGHT" -> LOW;
            case "MED", "MEDIUM", "MODERATE", "MID" -> MEDIUM;
            case "HIGH", "SEVERE", "STRONG", "CRITICAL" -> HIGH;
            default -> null;
        };
    }
}
