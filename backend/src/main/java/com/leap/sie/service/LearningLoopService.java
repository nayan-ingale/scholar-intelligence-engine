package com.leap.sie.service;

import com.leap.sie.common.enums.BlockerType;
import com.leap.sie.common.enums.OutcomeType;
import com.leap.sie.engine.SignalKeys;
import com.leap.sie.entity.Decision;
import com.leap.sie.entity.SignalWeight;
import com.leap.sie.repository.SignalWeightRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Learning loop (LLD §14): a recorded outcome nudges the global {@code SignalWeight}s with a
 * bounded, transparent rule (no trained model). BLOCKER_CONFIRMED → ×1.05 (cap), BLOCKER_WRONG →
 * ×0.95 (floor). The nudged signal is the one most associated with the decision's blocker, so the
 * engine's emphasis tracks ground truth over time.
 */
@Service
public class LearningLoopService {

    private static final double UP = 1.05;
    private static final double DOWN = 0.95;
    private static final double FLOOR = 1.0;
    private static final double CAP = 40.0;

    private final SignalWeightRepository weights;

    public LearningLoopService(SignalWeightRepository weights) {
        this.weights = weights;
    }

    /** Apply the bounded weight nudge implied by an outcome on a decision. */
    @Transactional
    public void applyNudge(OutcomeType type, Decision decision) {
        if (type == null || decision == null) {
            return;
        }
        String key = signalForBlocker(decision.getPrimaryBlocker());
        if (key == null) {
            return;
        }
        double factor = switch (type) {
            case BLOCKER_CONFIRMED -> UP;
            case BLOCKER_WRONG -> DOWN;
            // BOOKED / PAID / DROPPED / NO_RESPONSE / RESCHEDULED are neutral (no weight change).
            case BOOKED, PAID, DROPPED, NO_RESPONSE, RESCHEDULED -> 1.0;
        };
        if (factor == 1.0) {
            return;
        }
        nudge(key, factor);
    }

    private void nudge(String key, double factor) {
        SignalWeight row = weights.findBySignal(key).orElseGet(() -> {
            SignalWeight w = new SignalWeight();
            w.setSignal(key);
            w.setWeight(SignalWeightProvider.defaults().getOrDefault(key, SignalKeys.DEFAULT_WEIGHT));
            return w;
        });
        double next = Math.max(FLOOR, Math.min(CAP, row.getWeight() * factor));
        row.setWeight(next);
        weights.save(row);
    }

    /** Map a blocker to the engine signal whose emphasis the outcome should adjust. */
    private String signalForBlocker(BlockerType blocker) {
        if (blocker == null) {
            return null;
        }
        return switch (blocker) {
            case FINANCIAL -> SignalKeys.FINANCING;
            case DOCUMENTS -> SignalKeys.DOCS;
            case DISENGAGEMENT -> SignalKeys.CHAT_ENGAGEMENT;
            case COURSE_FIT -> SignalKeys.SHORTLIST_FEEDBACK;
            case COUNTRY -> SignalKeys.EXPLORATION_DEPTH;
            case FAMILY -> SignalKeys.TRUST;
            case NONE -> SignalKeys.STATED_INTENT;
        };
    }
}
