package com.leap.sdi.entity;

import com.leap.sdi.common.Ids;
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

/** A document the student uploaded (passport, SOP, transcripts) — a readiness signal. */
@Entity
@Table(name = "student_document")
@Getter
@Setter
@NoArgsConstructor
public class StudentDocument {

    @Id
    private String id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "student_id")
    private Student student;

    /** e.g. PASSPORT, SOP, TRANSCRIPT, IELTS. */
    private String type;

    /** e.g. UPLOADED, VERIFIED, MISSING. */
    private String status;

    private Instant at;

    @PrePersist
    void prePersist() {
        if (id == null) {
            id = Ids.newId();
        }
    }
}
