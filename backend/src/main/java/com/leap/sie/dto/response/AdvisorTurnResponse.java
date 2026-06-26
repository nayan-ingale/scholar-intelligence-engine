package com.leap.sie.dto.response;

import com.leap.sie.common.enums.RecommendationStrength;
import com.leap.sie.dto.engine.ProductOpportunity;

/**
 * FE-facing advisor turn slice (LLD §8). The student sees the reply + whether/how strongly to show
 * the Book-Counsellor CTA, plus an OPTIONAL {@code signals} digest of the AI's already-computed
 * conversation signals so the Live Intelligence Panel can light up (additive — null when absent).
 *
 * <p>DEMO-MODE intelligence extension (additive): {@code recommendedOpportunity} (nullable) drives
 * the student "Learn with Leap" card directly on the turn response; it is also mirrored inside
 * {@code signals.recommendedOpportunity}.
 */
public record AdvisorTurnResponse(
        String reply,
        boolean recommendCounsellor,
        RecommendationStrength recommendationStrength,
        AdvisorSignalsDigest signals,
        ProductOpportunity recommendedOpportunity
) {
}
