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

/** An education-loan / financing application or enquiry for the student. */
@Entity
@Table(name = "education_financing")
@Getter
@Setter
@NoArgsConstructor
public class EducationFinancing {

    @Id
    private String id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "student_id")
    private Student student;

    /** e.g. ENQUIRED, APPLIED, SANCTIONED, DISBURSED. */
    private String status;

    /** Requested amount in INR. */
    private Double amount;

    private String lender;

    private Instant at;

    @PrePersist
    void prePersist() {
        if (id == null) {
            id = Ids.newId();
        }
    }
}
