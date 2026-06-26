package com.leap.sie.service;

import com.leap.sie.config.DemoClock;
import com.leap.sie.dto.response.AiBriefResponse;
import com.leap.sie.dto.response.DecisionResponse;
import com.leap.sie.entity.AiBriefData;
import com.leap.sie.entity.Decision;

import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.LocalDate;

/**
 * The hand-off (LLD §3.2/§10): booking a counsellor persists an {@code AppointmentEvent}
 * (booked=true) + a {@code Milestone} (via {@link BookingTx}), then triggers a fresh decision and
 * the AI Brief — so the counsellor instantly has the student fully prepared. The decision/brief
 * Claude calls run outside any held DB tx (the booking write tx commits first).
 */
@Service
public class BookingService {

    private final BookingTx tx;
    private final DemoClock clock;
    private final DecisionService decisionService;
    private final AiBriefService aiBriefService;

    public BookingService(BookingTx tx, DemoClock clock,
                          DecisionService decisionService, AiBriefService aiBriefService) {
        this.tx = tx;
        this.clock = clock;
        this.decisionService = decisionService;
        this.aiBriefService = aiBriefService;
    }

    /** Book a counsellor → persist appointment+milestone → recompute decision + prepare AI Brief. */
    public BookingResult book(String studentId, Instant slot, String type) {
        AppointmentSnapshot appt = tx.persistBooking(studentId, slot, type);

        LocalDate today = clock.today();
        Decision decision = decisionService.recompute(studentId, today);
        AiBriefData brief = aiBriefService.prepare(studentId, today);

        DecisionResponse decisionResponse = DecisionMapper.toResponse(decision);
        // Stamp "Prepared {time}" from the just-recomputed decision so the hand-off brief matches
        // the counsellor's GET /students/{id} view (mirrors StudentReadTx).
        AiBriefResponse briefResponse = DecisionMapper.toBriefResponse(studentId, brief,
                decision != null ? decision.getCreatedAt() : null);
        return new BookingResult(appt, decisionResponse, briefResponse);
    }

    /** Booking response = appointment + the fresh decision + the AI Brief (the hand-off payload). */
    public record BookingResult(AppointmentSnapshot appointment, DecisionResponse decision,
                                AiBriefResponse aiBrief) {
    }

    /** FE-safe appointment view. */
    public record AppointmentSnapshot(String id, String studentId, Instant slot, String type, boolean booked) {
    }
}
