package com.leap.sdi.common.enums;

/**
 * Readiness band derived from the 0–100 engine score.
 * HOT ≥80 · WARM 60–79 · COOL 40–59 · AT_RISK &lt;40 (LLD §12).
 */
public enum ReadinessBand {
    HOT,
    WARM,
    COOL,
    AT_RISK
}
