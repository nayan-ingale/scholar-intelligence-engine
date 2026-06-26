package com.leap.sdi.common.enums;

/**
 * The kind of Leap product opportunity the {@code OpportunityEngine} can surface
 * (DEMO-MODE intelligence extension). Extensible — new rules add new types here.
 * {@code IELTS_LIY} / {@code PTE_LIY} / {@code DET_PREP} are the v1 "learn-it-yourself"
 * test-prep recommendations; the remaining values are easy-to-add rule stubs.
 */
public enum OpportunityType {
    IELTS_LIY,
    PTE_LIY,
    DET_PREP,
    EDUCATION_LOAN,
    VISA,
    SCHOLARSHIP,
    ACCOMMODATION
}
