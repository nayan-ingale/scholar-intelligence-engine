package com.leap.sie.entity;

import com.leap.sie.common.Ids;
import com.leap.sie.common.enums.OutcomeType;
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
 * A counsellor-recorded outcome. Feeds the learning loop (nudges SignalWeight) and
 * becomes a {@code previousOutcome} in the next DecisionContext. May close a Decision.
 */
@Entity
@Table(name = "outcome")
@Getter
@Setter
@NoArgsConstructor
public class Outcome {

    @Id
    private String id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "student_id")
    private Student student;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "counsellor_id")
    private Counsellor counsellor;

    /** The decision this outcome closes, if any. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "decision_id")
    private Decision decision;

    @Enumerated(EnumType.STRING)
    private OutcomeType type;

    @Column(columnDefinition = "text")
    private String note;

    private Instant at;

    @PrePersist
    void prePersist() {
        if (id == null) {
            id = Ids.newId();
        }
    }
}
