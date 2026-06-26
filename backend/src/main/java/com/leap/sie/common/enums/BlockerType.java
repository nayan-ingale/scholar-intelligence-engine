package com.leap.sdi.common.enums;

/**
 * Closed set of primary blockers (LLD §12). No admit-chance, no comparison.
 * The engine proposes a candidate; Claude {@code reason} finalises within this set.
 */
public enum BlockerType {
    FINANCIAL,
    FAMILY,
    COURSE_FIT,
    DOCUMENTS,
    DISENGAGEMENT,
    COUNTRY,
    NONE
}
