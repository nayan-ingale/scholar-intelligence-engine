package com.leap.sie.service;

import com.leap.sie.common.ApiException;
import com.leap.sie.entity.AppointmentEvent;
import com.leap.sie.entity.Milestone;
import com.leap.sie.entity.Student;
import com.leap.sie.repository.StudentRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

/**
 * Write-tx boundary for {@link BookingService} (separate bean → proxied tx) so the subsequent
 * recompute + AI Brief Claude calls happen outside any held tx (the booking is committed first).
 */
@Component
public class BookingTx {

    private final StudentRepository students;

    public BookingTx(StudentRepository students) {
        this.students = students;
    }

    @Transactional
    public BookingService.AppointmentSnapshot persistBooking(String studentId, Instant slot, String type) {
        Student student = students.findById(studentId)
                .orElseThrow(() -> ApiException.notFound("Student not found: " + studentId));

        // Idempotency guard: reject a second booking for the same upcoming slot so a double-submit
        // (or a retried request) can't create duplicate appointments + duplicate milestones.
        boolean alreadyBooked = student.getAppointments().stream()
                .anyMatch(a -> a.isBooked() && !a.isAttended() && slot.equals(a.getSlot()));
        if (alreadyBooked) {
            throw ApiException.conflict("You already have a session booked for this slot.");
        }

        AppointmentEvent appt = new AppointmentEvent();
        appt.setStudent(student);
        appt.setSlot(slot);
        appt.setType(type == null ? "counselling" : type);
        appt.setBooked(true);
        appt.setAttended(false);
        appt.setCreatedAt(Instant.now());
        student.getAppointments().add(appt);

        Milestone milestone = new Milestone();
        milestone.setStudent(student);
        milestone.setLabel("Booked a counsellor session");
        milestone.setStage(student.getStage());
        milestone.setAt(Instant.now());
        student.getMilestones().add(milestone);

        students.save(student);
        return new BookingService.AppointmentSnapshot(appt.getId(), studentId, slot, appt.getType(), true);
    }
}
