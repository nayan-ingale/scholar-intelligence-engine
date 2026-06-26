package com.leap.sie.entity;

import com.leap.sie.common.Ids;
import com.leap.sie.common.enums.ConcernLevel;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.List;

/**
 * Singleton "current live state" per student (LLD §7). Holds both:
 * <ul>
 *   <li>Exploration (behaviour) signals — written by the explore actions, and</li>
 *   <li>Conversation signals — extracted by the advisor turn (live Claude output).</li>
 * </ul>
 */
@Entity
@Table(name = "student_insight")
@Getter
@Setter
@NoArgsConstructor
public class StudentInsight {

    @Id
    private String id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "student_id", unique = true)
    private Student student;

    // --- Exploration (behaviour) signals ---
    private String selectedCountry;
    private Double budgetLpa;
    private String preferredCourse;
    private String degreeLevel;
    private String intake;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb")
    private List<String> filtersApplied;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb")
    private List<String> universitiesViewed;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb")
    private List<String> universitiesCompared;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb")
    private List<String> universitiesRemoved;

    private Integer timeSpentSec;

    // --- Conversation signals (extracted from chat) ---
    private Boolean scholarshipInterest;

    @Enumerated(EnumType.STRING)
    private ConcernLevel financialConcern;

    @Enumerated(EnumType.STRING)
    private ConcernLevel roiConcern;

    @Enumerated(EnumType.STRING)
    private ConcernLevel visaConcern;

    @Enumerated(EnumType.STRING)
    private ConcernLevel placementConcern;

    @Enumerated(EnumType.STRING)
    private ConcernLevel countryConcern;

    @Enumerated(EnumType.STRING)
    private ConcernLevel courseFitConcern;

    private String countryPreference;
    private String coursePreference;

    /** 0–100. */
    private Integer trustLevel;
    /** 0–100. */
    private Integer confidenceLevel;
    /** 0–100. */
    private Integer engagementLevel;

    @Column(columnDefinition = "text")
    private String conversationSummary;

    /**
     * The student's study-abroad profile, built up naturally from the chat (DEMO-MODE intelligence
     * extension). Additive JSON column; {@code AdvisorService} merges each turn's non-null fields
     * in (non-null wins). All sub-fields nullable (null = "Unknown"). {@code ddl-auto=create-drop}
     * makes adding this column safe for the demo.
     */
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "profile", columnDefinition = "jsonb")
    private com.leap.sie.dto.llm.StudentProfile profile;

    private Instant updatedAt;

    @PrePersist
    void prePersist() {
        if (id == null) {
            id = Ids.newId();
        }
    }
}
