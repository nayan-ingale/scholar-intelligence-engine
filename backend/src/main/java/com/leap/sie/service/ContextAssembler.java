package com.leap.sie.service;

import com.leap.sie.dto.engine.DecisionContext;
import com.leap.sie.entity.AppointmentEvent;
import com.leap.sie.entity.Outcome;
import com.leap.sie.entity.ShortlistCollege;
import com.leap.sie.entity.Student;
import com.leap.sie.entity.University;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Builds the engine input {@link DecisionContext} from a fully-loaded {@code Student}
 * (via {@code findWithSignalsById}). Must be called inside the read transaction so all lazy
 * collections + the singleton insight are initialised before the engine/Claude consume them.
 */
public final class ContextAssembler {

    private ContextAssembler() {
    }

    /**
     * @param student                 loaded with its signal graph (insight + collections)
     * @param forDate                 the decision date
     * @param weights                 the current signal weights
     * @param outcomes                previous outcomes (most-recent first) — learning-loop context
     * @param chatMessageCount        count of USER chat messages (loaded by DecisionTx)
     * @param shortlistedUniversities resolved University rows the student shortlisted (loaded by DecisionTx)
     * @param catalog                 full university catalog (loaded by DecisionTx)
     */
    public static DecisionContext assemble(Student student, LocalDate forDate,
                                           Map<String, Double> weights, List<Outcome> outcomes,
                                           int chatMessageCount,
                                           List<University> shortlistedUniversities,
                                           List<University> catalog) {
        int shortlistCount = 0;
        int removedCount = 0;
        for (ShortlistCollege sc : safe(student.getShortlist())) {
            if (sc.isRemoved()) {
                removedCount++;
            } else {
                shortlistCount++;
            }
        }

        int likedCount = safe(student.getLikedCourses()).size();
        int documentsCount = safe(student.getDocuments()).size();
        int paymentsCount = safe(student.getPayments()).size();
        boolean hasFinancing = !safe(student.getFinancing()).isEmpty();

        boolean hasBooking = false;
        boolean attended = false;
        for (AppointmentEvent a : safe(student.getAppointments())) {
            if (a.isBooked()) {
                hasBooking = true;
            }
            if (a.isAttended()) {
                attended = true;
            }
        }

        return new DecisionContext(
                student.getId(),
                forDate,
                student.getStage(),
                student.getInsight(),
                shortlistCount,
                likedCount,
                removedCount,
                documentsCount,
                paymentsCount,
                hasFinancing,
                hasBooking,
                attended,
                outcomes == null ? List.of() : new ArrayList<>(outcomes),
                weights,
                chatMessageCount,
                shortlistedUniversities == null ? List.of() : new ArrayList<>(shortlistedUniversities),
                catalog == null ? List.of() : new ArrayList<>(catalog)
        );
    }

    private static <T> List<T> safe(List<T> list) {
        return list == null ? List.of() : list;
    }
}
