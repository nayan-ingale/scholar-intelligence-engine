package com.leap.sie.entity;

import com.leap.sie.common.Ids;
import com.leap.sie.common.enums.BlockerType;
import com.leap.sie.common.enums.Channel;
import com.leap.sie.common.enums.Owner;
import com.leap.sie.common.enums.ReadinessBand;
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
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * One decision snapshot per (student, forDate) — LLD §7. Holds:
 * <ol>
 *   <li>the deterministic engine block (readiness, band, contributions),</li>
 *   <li>the Claude {@code reason} block (blocker, owner, channel, talking points, NBA…), and</li>
 *   <li>the {@code aiBrief} — the counsellor briefing from {@code prepareMeeting}, stored as a
 *       JSON column on this row (NOT a separate entity).</li>
 * </ol>
 */
@Entity
@Table(
        name = "decision",
        uniqueConstraints = @UniqueConstraint(name = "uk_decision_student_date", columnNames = {"student_id", "for_date"})
)
@Getter
@Setter
@NoArgsConstructor
public class Decision {

    @Id
    private String id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "student_id")
    private Student student;

    @Column(name = "for_date")
    private LocalDate forDate;

    // --- Deterministic engine block ---
    /** 0–100 engine-computed readiness (always the engine's). */
    private int readiness;

    @Enumerated(EnumType.STRING)
    private ReadinessBand readinessBand;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb")
    private List<SignalContributionData> contributions = new ArrayList<>();

    /** 0–100 engine-computed interest (observable exploration + engagement). */
    private int interest;

    /** 0–100 engine-computed trust (relationship depth + commitment). */
    private int trust;

    /** 0–100 engine-computed profile fit (student vs their shortlisted universities). */
    private int profileFit;

    // --- Claude reason block ---
    @Enumerated(EnumType.STRING)
    private BlockerType primaryBlocker;

    @Column(columnDefinition = "text")
    private String blockerEvidence;

    @Enumerated(EnumType.STRING)
    private Owner recommendedOwner;

    @Enumerated(EnumType.STRING)
    private Channel recommendedChannel;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb")
    private List<String> talkingPoints = new ArrayList<>();

    @Column(columnDefinition = "text")
    private String nextBestAction;

    @Column(columnDefinition = "text")
    private String whatsappDraft;

    private String expectedMilestone;

    @Column(columnDefinition = "text")
    private String reasoning;

    /** Claude's confidence in the reasoning, 0–100. */
    private int confidence;

    private String model;

    // --- AI Brief (counsellor briefing) — JSON column, not a separate entity ---
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "ai_brief", columnDefinition = "jsonb")
    private AiBriefData aiBrief;

    private Instant createdAt;

    @PrePersist
    void prePersist() {
        if (id == null) {
            id = Ids.newId();
        }
    }
}
