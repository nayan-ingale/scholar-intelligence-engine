package com.leap.sdi.dto.response;

import com.leap.sdi.common.enums.AnswerConfidence;
import com.leap.sdi.common.enums.RecommendationStrength;

import java.time.Instant;

/** A chat message for the FE (LLD §8). Assistant rows carry the per-turn control fields. */
public record ChatMessageDto(
        String id,
        String role,
        String content,
        Instant at,
        AnswerConfidence answerConfidence,
        Boolean recommendCounsellor,
        RecommendationStrength recommendationStrength
) {
}
