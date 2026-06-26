package com.leap.sie.service;

import com.leap.sie.config.DemoClock;
import com.leap.sie.dto.request.OutcomeRequest;
import com.leap.sie.dto.response.DecisionResponse;
import com.leap.sie.dto.response.OutcomeDto;
import com.leap.sie.entity.Decision;
import org.springframework.stereotype.Service;

/**
 * Record an outcome → nudge weights → recompute (LLD §10/§14). The save + bounded weight nudge run
 * in a write tx ({@link OutcomeTx}); the recompute then makes its own live Claude call outside any
 * held tx and returns the updated decision so the FE reflects the learning loop immediately.
 */
@Service
public class OutcomeService {

    private final OutcomeTx tx;
    private final DecisionService decisionService;
    private final DemoClock clock;

    public OutcomeService(OutcomeTx tx, DecisionService decisionService, DemoClock clock) {
        this.tx = tx;
        this.decisionService = decisionService;
        this.clock = clock;
    }

    /** Record the outcome + nudge, then recompute the decision. */
    public RecordResult record(String studentId, OutcomeRequest req) {
        OutcomeDto saved = tx.persistAndNudge(studentId, req, clock.today());
        Decision updated = decisionService.recompute(studentId, clock.today());
        return new RecordResult(saved, DecisionMapper.toResponse(updated));
    }

    /** {outcome, updatedDecision} — the learning-loop response (LLD §8). */
    public record RecordResult(OutcomeDto outcome, DecisionResponse updatedDecision) {
    }
}
