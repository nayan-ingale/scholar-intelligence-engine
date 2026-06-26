package com.leap.sdi.entity;

import com.leap.sdi.common.Ids;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "university")
@Getter
@Setter
@NoArgsConstructor
public class University {

    @Id
    private String id;

    private String name;

    private String country;

    private String city;

    /** Global ranking (lower = better). */
    private Integer ranking;

    /** Indicative annual tuition in lakhs per annum (LPA). */
    private Double tuitionLpa;

    /**
     * Required English test (IELTS | PTE | DET) or {@code null} if none/unknown — DEMO-MODE
     * intelligence extension, set in {@code CatalogSeed}. Drives the {@code OpportunityEngine}.
     */
    private String requiredExam;

    /** Minimum English-test score this university expects (test-specific), or {@code null}. */
    private Integer minScore;

    @PrePersist
    void prePersist() {
        if (id == null) {
            id = Ids.newId();
        }
    }
}
