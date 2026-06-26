package com.leap.sdi.entity;

import com.leap.sdi.common.Ids;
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

/** Student's feedback on a shortlist (e.g. "too expensive", "want higher ranked"). */
@Entity
@Table(name = "shortlist_feedback")
@Getter
@Setter
@NoArgsConstructor
public class ShortlistFeedback {

    @Id
    private String id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "student_id")
    private Student student;

    @Column(columnDefinition = "text")
    private String feedback;

    private Instant at;

    @PrePersist
    void prePersist() {
        if (id == null) {
            id = Ids.newId();
        }
    }
}
