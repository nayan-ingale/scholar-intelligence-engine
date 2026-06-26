package com.leap.sdi.entity;

import com.leap.sdi.common.Ids;
import com.leap.sdi.common.enums.AnswerConfidence;
import com.leap.sdi.common.enums.RecommendationStrength;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/**
 * One message in the conversation. {@code role} is USER or ASSISTANT; assistant rows
 * carry the per-turn control fields (answerConfidence, recommendCounsellor,
 * recommendationStrength). Ordered within a conversation by {@code seq}.
 */
@Entity
@Table(name = "chat_message")
@Getter
@Setter
@NoArgsConstructor
public class ChatMessage {

    @Id
    private String id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "conversation_id")
    private ChatConversation conversation;

    /** USER | ASSISTANT. */
    private String role;

    @Column(columnDefinition = "text")
    private String content;

    /** Monotonic order within the conversation. */
    private Integer seq;

    private Instant at;

    // --- Per-turn control (assistant rows only) ---
    @Enumerated(EnumType.STRING)
    private AnswerConfidence answerConfidence;

    private Boolean recommendCounsellor;

    @Enumerated(EnumType.STRING)
    private RecommendationStrength recommendationStrength;

    @PrePersist
    void prePersist() {
        if (id == null) {
            id = Ids.newId();
        }
    }
}
