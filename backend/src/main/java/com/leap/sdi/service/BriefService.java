package com.leap.sdi.service;

import com.leap.sdi.config.DemoClock;
import com.leap.sdi.dto.response.BriefResponse;
import com.leap.sdi.dto.response.DecisionSummary;
import com.leap.sdi.entity.Counsellor;
import com.leap.sdi.entity.Decision;
import com.leap.sdi.entity.Student;
import com.leap.sdi.repository.CounsellorRepository;
import com.leap.sdi.repository.StudentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * Counsellor Daily Brief (LLD §10): the "interacted yesterday" headline count + a ranked, flagged
 * queue built from each student's decision snapshot. Ranking = readiness × opportunity, so HOT/at-
 * risk students that need attention rise to the top.
 */
@Service
public class BriefService {

    private static final Logger log = LoggerFactory.getLogger(BriefService.class);

    private final StudentRepository students;
    private final CounsellorRepository counsellors;
    private final DecisionService decisionService;
    private final DemoClock clock;

    public BriefService(StudentRepository students, CounsellorRepository counsellors,
                        DecisionService decisionService, DemoClock clock) {
        this.students = students;
        this.counsellors = counsellors;
        this.decisionService = decisionService;
        this.clock = clock;
    }

    @Transactional
    public BriefResponse brief(String counsellorId, LocalDate date) {
        LocalDate forDate = date != null ? date : clock.today();
        // Scope the queue to THIS counsellor's assigned students (insight eager-fetched). Each
        // counsellor sees only their own roster — no cross-counsellor leakage in the Daily Brief.
        List<Student> roster = students.findByCounsellorId(counsellorId);

        String counsellorName = counsellors.findById(counsellorId)
                .map(Counsellor::getName)
                .orElse(null);

        int interactedYesterday = (int) roster.stream()
                .filter(s -> interactedOn(s, forDate.minusDays(1)))
                .count();

        List<DecisionSummary> queue = roster.stream()
                .map(s -> {
                    try {
                        // Engine-only, always reflects latest signals; AI text preserved if already computed.
                        java.time.Instant insightUpdatedAt = s.getInsight() != null
                                ? s.getInsight().getUpdatedAt() : null;
                        return decisionService.getDecisionForBrief(s.getId(), forDate, insightUpdatedAt);
                    } catch (Exception e) {
                        log.warn("Decision computation failed for student {} — skipping from brief: {}",
                                s.getId(), e.getMessage());
                        return null;
                    }
                })
                .filter(Objects::nonNull)
                .map(BriefService::toSummary)
                .sorted(Comparator.comparingDouble(BriefService::rankScore).reversed())
                .collect(Collectors.toList());

        return new BriefResponse(forDate, counsellorName, interactedYesterday, queue);
    }

    /** A student "interacted" on a day if their insight was updated then (proxy for chat/explore). */
    private boolean interactedOn(Student s, LocalDate day) {
        if (s.getInsight() == null || s.getInsight().getUpdatedAt() == null) {
            return false;
        }
        LocalDate updated = LocalDate.ofInstant(s.getInsight().getUpdatedAt(), ZoneOffset.UTC);
        return !updated.isBefore(day) && updated.isBefore(day.plusDays(1));
    }

    static DecisionSummary toSummary(Decision d) {
        return new DecisionSummary(
                d.getStudent() != null ? d.getStudent().getId() : null,
                d.getStudent() != null ? d.getStudent().getName() : null,
                d.getReadiness(), d.getReadinessBand(), d.getPrimaryBlocker(),
                d.getRecommendedOwner(), d.getNextBestAction());
    }

    /**
     * Ranking heuristic: prioritise students who most need a touch. AT_RISK and high-readiness
     * (about to convert) both score high; mid-band coasts lower.
     */
    private static double rankScore(DecisionSummary s) {
        int r = s.readiness();
        double base = switch (s.band()) {
            case AT_RISK -> 90 + (40 - Math.min(40, r));      // most urgent
            case HOT -> 80 + r * 0.2;                         // close to converting
            case WARM -> 50 + r * 0.2;
            case COOL -> 30 + r * 0.2;
        };
        // A clear blocker nudges priority up (actionable).
        if (s.primaryBlocker() != null && s.primaryBlocker() != com.leap.sdi.common.enums.BlockerType.NONE) {
            base += 5;
        }
        return base;
    }

    /** Kept for reference: the yesterday window the brief scans. */
    @SuppressWarnings("unused")
    private static Instant startOfDay(LocalDate day) {
        return day.atStartOfDay(ZoneOffset.UTC).toInstant();
    }
}
