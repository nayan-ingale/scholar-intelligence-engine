package com.leap.sie.service;

import com.leap.sie.engine.SignalKeys;
import com.leap.sie.entity.SignalWeight;
import com.leap.sie.repository.SignalWeightRepository;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

/**
 * Loads the tunable {@code SignalWeight} rows into the {@code Map<String,Double>} the pure engine
 * consumes (LLD §12 — weights live in the DB, are passed <em>into</em> the I/O-free engine, and
 * the learning loop nudges them). Falls back to the research-ranked defaults for any missing key.
 */
@Component
public class SignalWeightProvider {

    private final SignalWeightRepository repository;

    public SignalWeightProvider(SignalWeightRepository repository) {
        this.repository = repository;
    }

    /** Research-ranked default weights (also what {@code DataSeeder} seeds). */
    public static Map<String, Double> defaults() {
        Map<String, Double> w = new HashMap<>();
        w.put(SignalKeys.STAGE, 30.0);
        w.put(SignalKeys.PAYMENT, 14.0);
        w.put(SignalKeys.SHORTLIST_FEEDBACK, 9.0);
        w.put(SignalKeys.BOOKING, 10.0);
        w.put(SignalKeys.ATTENDANCE, 9.0);
        w.put(SignalKeys.SHORTLIST, 8.0);
        w.put(SignalKeys.LIKE, 6.0);
        w.put(SignalKeys.DOCS, 8.0);
        w.put(SignalKeys.FINANCING, 7.0);
        w.put(SignalKeys.CHAT_ENGAGEMENT, 12.0);
        w.put(SignalKeys.EXPLORATION_DEPTH, 8.0);
        w.put(SignalKeys.STATED_INTENT, 10.0);
        w.put(SignalKeys.TRUST, 8.0);
        return w;
    }

    /** Current weights = defaults overlaid with any persisted {@code SignalWeight} rows. */
    public Map<String, Double> currentWeights() {
        Map<String, Double> w = defaults();
        for (SignalWeight row : repository.findAll()) {
            if (row.getSignal() != null) {
                w.put(row.getSignal(), row.getWeight());
            }
        }
        return w;
    }
}
