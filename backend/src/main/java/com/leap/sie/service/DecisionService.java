package com.leap.sie.service;

import com.leap.sie.dto.engine.DecisionContext;
import com.leap.sie.dto.engine.DeterministicDecision;
import com.leap.sie.dto.llm.DecisionReasoning;
import com.leap.sie.entity.Decision;
import com.leap.sie.llm.AiGateway;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.LocalDate;

/**
 * The heart (LLD §10): orchestrates engine + AI gateway + persistence for a student's decision.
 *
 * <p>Flow: {@link DecisionTx#prepare} (read tx) loads the signal graph, builds the
 * {@link DecisionContext}, and runs the pure {@code DecisionEngine}. The
 * {@code AiGateway.decisionReasoning} call then runs here with NO DB transaction open (LLD §10).
 * Finally {@link DecisionTx#persist} (write tx) upserts the snapshot. The 0–100 score is always the
 * engine's; the AI owns the narrative. With the gateway unconfigured the AI step is SKIPPED with a
 * warning — never mocked.
 */
@Service
public class DecisionService {

    private static final Logger log = LoggerFactory.getLogger(DecisionService.class);

    private final DecisionTx tx;
    private final AiGateway claude;

    public DecisionService(DecisionTx tx, AiGateway claude) {
        this.tx = tx;
        this.claude = claude;
    }

    /** Snapshot if present for (student, date); otherwise compute + persist a fresh one. */
    public Decision getOrComputeDecision(String studentId, LocalDate date) {
        return tx.find(studentId, date).orElseGet(() -> recompute(studentId, date));
    }

    /** Always recompute (engine + live Claude) and upsert the snapshot for (student, date). */
    public Decision recompute(String studentId, LocalDate date) {
        Prepared prepared = tx.prepare(studentId, date);

        DecisionReasoning reasoning = null;
        if (claude.isAvailable()) {
            try {
                reasoning = claude.decisionReasoning(prepared.context(), prepared.deterministic());
            } catch (Exception e) {
                log.warn("Decision reasoning failed for {} — using engine-only score: {}", studentId, e.getMessage());
            }
        } else {
            log.warn("AI Gateway not configured — decision for {} computed by engine only "
                    + "(no live reasoning). It will be enriched live once the gateway is set.", studentId);
        }

        // Confidence is engine-owned; AI no longer contributes to the number.
        int confidence = prepared.baseConfidence();
        String model = claude.isAvailable() ? "ai-gateway" : "engine-only";
        return tx.persist(studentId, date, prepared.deterministic(), reasoning, confidence, model);
    }

    /**
     * Fast, always-fresh computation for the brief queue. Engine-only — no AI call, no timeout risk.
     * The brief needs current readiness/band/blocker; AI-generated text (nextBestAction, talkingPoints)
     * is written by the full {@link #recompute} path when the counsellor opens the student detail.
     *
     * <p>Upserts the Decision row so the student detail view still has a snapshot to load even if
     * the counsellor hasn't triggered a full AI recompute yet.
     */
    public Decision computeEngineOnly(String studentId, LocalDate date) {
        Prepared prepared = tx.prepare(studentId, date);
        return tx.persist(studentId, date, prepared.deterministic(), null,
                prepared.baseConfidence(), "engine-brief");
    }

    /**
     * Used by the brief queue: return the Decision for (student, date) using smart staleness logic.
     * <ul>
     *   <li>No Decision for today → compute engine-only (always works, never throws).</li>
     *   <li>Decision exists but student insight was updated after it → recompute engine-only
     *       so the brief reflects the new activity immediately.</li>
     *   <li>Decision is fresh → return the cached version (preserves AI reasoning text).</li>
     * </ul>
     *
     * @param insightUpdatedAt the student's {@code StudentInsight.updatedAt}; may be null
     */
    public Decision getDecisionForBrief(String studentId, LocalDate date, java.time.Instant insightUpdatedAt) {
        return tx.find(studentId, date).map(cached -> {
            if (insightUpdatedAt != null && cached.getCreatedAt() != null
                    && insightUpdatedAt.isAfter(cached.getCreatedAt())) {
                return computeEngineOnly(studentId, date);
            }
            return cached;
        }).orElseGet(() -> computeEngineOnly(studentId, date));
    }

    /** Internal holder for the prepared (pre-Claude) computation. */
    public record Prepared(DecisionContext context, DeterministicDecision deterministic, int baseConfidence) {
    }
}
