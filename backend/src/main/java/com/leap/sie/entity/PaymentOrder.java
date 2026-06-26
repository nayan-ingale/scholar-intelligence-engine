package com.leap.sie.entity;

import com.leap.sie.common.Ids;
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

/** A payment the student made (e.g. counselling fee, deposit) — a strong intent signal. */
@Entity
@Table(name = "payment_order")
@Getter
@Setter
@NoArgsConstructor
public class PaymentOrder {

    @Id
    private String id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "student_id")
    private Student student;

    /** Amount in INR. */
    private Double amount;

    /** e.g. COUNSELLING_FEE, DEPOSIT. */
    private String purpose;

    /** e.g. PAID, PENDING, FAILED. */
    private String status;

    private Instant at;

    @PrePersist
    void prePersist() {
        if (id == null) {
            id = Ids.newId();
        }
    }
}
