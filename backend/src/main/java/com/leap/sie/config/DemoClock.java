package com.leap.sdi.config;

import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.LocalDate;

/**
 * Mutable demo clock. "Today" is initialised from {@code demo.today} and can be advanced
 * at runtime by the simulation controls (advance-day), so the brief reflects "yesterday".
 */
@Component
public class DemoClock {

    @Value("${demo.today:2026-06-26}")
    private String configuredToday;

    private LocalDate today;

    @PostConstruct
    void init() {
        this.today = LocalDate.parse(configuredToday);
    }

    /** Current demo date. */
    public LocalDate today() {
        return today;
    }

    /** Advance the demo clock by one day and return the new date. */
    public LocalDate advanceDay() {
        this.today = this.today.plusDays(1);
        return this.today;
    }
}
