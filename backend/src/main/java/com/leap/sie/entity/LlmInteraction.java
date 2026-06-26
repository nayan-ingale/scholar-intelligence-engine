package com.leap.sie.entity;

import com.leap.sie.common.Ids;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/**
 * Synapse-style log of every Claude call (LLD §13) — one choke point, three tasks
 * (advisorTurn / reason / prepareMeeting). Standalone table; logged for observability.
 */
@Entity
@Table(name = "llm_interaction")
@Getter
@Setter
@NoArgsConstructor
public class LlmInteraction {

    @Id
    private String id;

    /** Optional — the student this call was for (advisorTurn / reason / prepareMeeting). */
    @Column(name = "student_id")
    private String studentId;

    /** advisorTurn | reason | prepareMeeting. */
    private String task;

    private String model;

    @Column(columnDefinition = "text")
    private String request;

    @Column(columnDefinition = "text")
    private String response;

    private Integer inputTokens;

    private Integer outputTokens;

    private Long latencyMs;

    private boolean success;

    @Column(columnDefinition = "text")
    private String error;

    private Instant at;

    @PrePersist
    void prePersist() {
        if (id == null) {
            id = Ids.newId();
        }
    }
}
