package com.leap.sie.service;

import com.leap.sie.dto.llm.AiBrief;
import com.leap.sie.entity.AiBriefData;
import com.leap.sie.llm.AiGateway;
import com.leap.sie.llm.MeetingContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.LocalDate;

/**
 * Produces the counsellor "AI Brief" (LLD §10): assemble conversation + signals + the latest
 * decision → {@code AiGateway.aiBriefPreparation} → persist the {@code aiBrief} JSON on the
 * {@code Decision} row (via {@link AiBriefTx}). The AI call is outside the held DB tx;
 * skipped with a warning (never mocked) when the gateway is not configured.
 */
@Service
public class AiBriefService {

    private static final Logger log = LoggerFactory.getLogger(AiBriefService.class);

    private final AiBriefTx tx;
    private final AiGateway claude;
    private final DecisionService decisionService;

    public AiBriefService(AiBriefTx tx, AiGateway claude, DecisionService decisionService) {
        this.tx = tx;
        this.claude = claude;
        this.decisionService = decisionService;
    }

    /** Return the persisted AI Brief if present; otherwise compute it live (and persist). */
    public AiBriefData getOrPrepare(String studentId, LocalDate date) {
        AiBriefData existing = tx.existingBrief(studentId, date);
        if (existing != null) {
            return existing;
        }
        return prepare(studentId, date);
    }

    /** Compute the AI Brief live and persist it on the decision snapshot. */
    public AiBriefData prepare(String studentId, LocalDate date) {
        // The brief is grounded in the decision — ensure one exists first.
        decisionService.getOrComputeDecision(studentId, date);

        if (!claude.isAvailable()) {
            log.warn("AI Gateway not configured — AI Brief for {} skipped (computes live once it is set).",
                    studentId);
            return null;
        }

        MeetingContext ctx = tx.loadMeetingContext(studentId, date);
        AiBrief brief = claude.aiBriefPreparation(ctx);
        // The engine-computed inputs on ctx are authoritative for the deterministic fields.
        return tx.saveBrief(studentId, date, brief, ctx);
    }
}
