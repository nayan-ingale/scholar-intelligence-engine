package com.leap.sdi.common.enums;

/**
 * How strongly the advisor recommends booking a counsellor. The FE maps this to the CTA:
 * NONE → no CTA · SOFT → inline suggestion · STRONG → prominent Book-Counsellor CTA.
 */
public enum RecommendationStrength {
    NONE,
    SOFT,
    STRONG
}
