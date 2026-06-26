package com.leap.sie.service;

import com.leap.sie.common.ApiException;
import com.leap.sie.common.enums.ConcernLevel;
import com.leap.sie.common.enums.InjectSignalType;
import com.leap.sie.entity.Student;
import com.leap.sie.entity.StudentInsight;
import com.leap.sie.repository.StudentInsightRepository;
import com.leap.sie.repository.StudentRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

/**
 * Write-tx boundary for {@link SimulationService} (separate bean → proxied tx) so the recompute
 * Claude call stays outside the held tx. Translates an injected demo {@link InjectSignalType} into
 * a concrete {@code StudentInsight} mutation so the readiness/decision visibly moves on recompute.
 */
@Component
public class SimulationTx {

    private final StudentRepository students;
    private final StudentInsightRepository insights;

    public SimulationTx(StudentRepository students, StudentInsightRepository insights) {
        this.students = students;
        this.insights = insights;
    }

    @Transactional
    public String applySignal(String studentId, InjectSignalType type) {
        Student student = students.findById(studentId)
                .orElseThrow(() -> ApiException.notFound("Student not found: " + studentId));
        StudentInsight in = insights.findByStudentId(studentId).orElseGet(() -> {
            StudentInsight fresh = new StudentInsight();
            fresh.setStudent(student);
            return fresh;
        });

        String created = switch (type) {
            case FINANCIAL_CONCERN -> {
                in.setFinancialConcern(ConcernLevel.HIGH);
                in.setRoiConcern(bump(in.getRoiConcern()));
                yield "Raised financial concern (HIGH)";
            }
            case VISA_CONCERN -> {
                in.setVisaConcern(ConcernLevel.HIGH);
                yield "Raised visa concern (HIGH)";
            }
            case PLACEMENT_CONCERN -> {
                in.setPlacementConcern(ConcernLevel.HIGH);
                in.setRoiConcern(bump(in.getRoiConcern()));
                yield "Raised placement/ROI concern (HIGH)";
            }
            case DISENGAGEMENT -> {
                in.setEngagementLevel(Math.max(0, nz(in.getEngagementLevel()) - 30));
                in.setTrustLevel(Math.max(0, nz(in.getTrustLevel()) - 15));
                yield "Disengagement signalled (engagement -30)";
            }
            case DOCUMENT_PENDING -> {
                in.setCourseFitConcern(bump(in.getCourseFitConcern()));
                in.setConfidenceLevel(Math.max(0, nz(in.getConfidenceLevel()) - 10));
                yield "Documents pending signalled";
            }
            case HIGH_INTENT -> {
                in.setConfidenceLevel(Math.min(100, nz(in.getConfidenceLevel()) + 30));
                in.setEngagementLevel(Math.min(100, nz(in.getEngagementLevel()) + 25));
                in.setTrustLevel(Math.min(100, nz(in.getTrustLevel()) + 15));
                yield "High intent signalled (confidence +30, engagement +25)";
            }
        };

        in.setUpdatedAt(Instant.now());
        insights.save(in);
        students.save(student);
        return created;
    }

    /** Nudge a concern one level up (NONE→LOW→MED→HIGH, capped at HIGH). */
    private static ConcernLevel bump(ConcernLevel current) {
        return switch (current == null ? ConcernLevel.NONE : current) {
            case NONE -> ConcernLevel.LOW;
            case LOW -> ConcernLevel.MEDIUM;
            case MEDIUM, HIGH -> ConcernLevel.HIGH;
        };
    }

    private static int nz(Integer v) {
        return v == null ? 0 : v;
    }
}
