package com.leap.sdi.dto.response;

import java.util.List;

/**
 * The single persistent advisor conversation (LLD §8): {conversationId, messages[]}, plus an
 * OPTIONAL {@code signals} digest built from the student's CURRENT persisted conversation signals
 * so the Live Intelligence Panel hydrates on load (additive — null until any signals exist).
 */
public record ConversationResponse(
        String conversationId,
        List<ChatMessageDto> messages,
        AdvisorSignalsDigest signals
) {
}
