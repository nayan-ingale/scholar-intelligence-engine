package com.leap.sie.service;

import com.leap.sie.config.DemoClock;
import com.leap.sie.dto.request.InjectRequest;
import com.leap.sie.dto.response.DecisionResponse;
import org.springframework.stereotype.Service;

import java.time.LocalDate;

/**
 * Demo simulation controls (LLD §10/§14): {@code advanceDay} rolls the {@code DemoClock} forward
 * (so the brief reflects "yesterday"), and {@code inject} synthesises a live behaviour signal for a
 * student and recomputes — the "watch the readiness move live" moment. The recompute Claude call is
 * outside the held write tx.
 */
@Service
public class SimulationService {

    private final DemoClock clock;
    private final SimulationTx tx;
    private final DecisionService decisionService;

    public SimulationService(DemoClock clock, SimulationTx tx, DecisionService decisionService) {
        this.clock = clock;
        this.tx = tx;
        this.decisionService = decisionService;
    }

    /** Roll the demo clock forward one day; return the new date. */
    public LocalDate advanceDay() {
        return clock.advanceDay();
    }

    /** Inject a synthetic signal for a student, then recompute the decision. */
    public InjectResult inject(InjectRequest req) {
        String created = tx.applySignal(req.studentId(), req.signalType());
        DecisionResponse updated = DecisionMapper.toResponse(
                decisionService.recompute(req.studentId(), clock.today()));
        return new InjectResult(created, updated);
    }

    /** {createdSignal, updatedDecision} for the inject control. */
    public record InjectResult(String createdSignal, DecisionResponse updatedDecision) {
    }
}
