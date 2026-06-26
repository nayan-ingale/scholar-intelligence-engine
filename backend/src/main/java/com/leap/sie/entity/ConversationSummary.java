package com.leap.sie.entity;

import com.leap.sie.common.Ids;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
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
 * The Gangajal seam (LLD §7): post-booking call/WhatsApp risk-shaped summaries.
 * Distinct from the pre-booking live student-AI {@link ChatConversation}; kept for the
 * "consume Gangajal, don't rebuild it" roadmap story.
 */
@Entity
@Table(name = "conversation_summary")
@Getter
@Setter
@NoArgsConstructor
public class ConversationSummary {

    @Id
    private String id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "student_id")
    private Student student;

    /** Channel of the summarised interaction, e.g. CALL / WHATSAPP. */
    private String channel;

    @Column(columnDefinition = "text")
    private String summary;

    /** Risk-shaped tag lifted from the interaction, e.g. financial / disengagement. */
    private String riskTag;

    private Instant at;

    @PrePersist
    void prePersist() {
        if (id == null) {
            id = Ids.newId();
        }
    }
}
