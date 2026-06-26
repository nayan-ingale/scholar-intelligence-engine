package com.leap.sdi.entity;

import com.leap.sdi.common.Ids;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Tunable weight for one signal, passed into the pure engine. Defaulted from the research
 * ranking + conversation weights; the learning loop nudges it (bounded ×1.05 / ×0.95).
 * Standalone table (LLD §6). Looked up by {@code signal}.
 */
@Entity
@Table(
        name = "signal_weight",
        uniqueConstraints = @UniqueConstraint(name = "uk_signal_weight_signal", columnNames = {"signal"})
)
@Getter
@Setter
@NoArgsConstructor
public class SignalWeight {

    @Id
    private String id;

    /** The signal key (e.g. a SignalType name or a derived key). */
    @Column(nullable = false)
    private String signal;

    private double weight;

    @PrePersist
    void prePersist() {
        if (id == null) {
            id = Ids.newId();
        }
    }
}
