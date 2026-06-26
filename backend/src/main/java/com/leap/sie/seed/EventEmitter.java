package com.leap.sie.seed;

import com.leap.sie.entity.AppointmentEvent;
import com.leap.sie.entity.Course;
import com.leap.sie.entity.EducationFinancing;
import com.leap.sie.entity.LikedCourse;
import com.leap.sie.entity.PaymentOrder;
import com.leap.sie.entity.ShortlistCollege;
import com.leap.sie.entity.Student;
import com.leap.sie.entity.StudentDocument;

import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Emits the typed funnel signal rows for an archetype (LLD §20): liked courses, shortlisted
 * colleges (incl. removed), documents, payments, financing, and appointments — dated within the
 * journey window and drawn from the catalog matching the student's target country/discipline.
 * Deterministic given the seeded RNG.
 */
public final class EventEmitter {

    private EventEmitter() {
    }

    public static void emit(Student student, Archetype arch, List<Course> catalog, LocalDate today,
                            Random rng) {
        List<Course> matches = relevantCourses(student, catalog);
        if (matches.isEmpty()) {
            matches = catalog;
        }

        // Liked courses.
        for (int i = 0; i < arch.likedCount() && i < matches.size(); i++) {
            LikedCourse lc = new LikedCourse();
            lc.setStudent(student);
            lc.setCourse(matches.get(i));
            lc.setAt(daysAgo(today, 2 + rng.nextInt(10), rng));
            student.getLikedCourses().add(lc);
        }

        // Shortlisted (kept).
        for (int i = 0; i < arch.shortlistCount() && i < matches.size(); i++) {
            ShortlistCollege sc = new ShortlistCollege();
            sc.setStudent(student);
            sc.setCourse(matches.get(i));
            sc.setRemoved(false);
            sc.setAt(daysAgo(today, 2 + rng.nextInt(8), rng));
            student.getShortlist().add(sc);
        }
        // Removed shortlist entries (dissatisfaction signal) — taken from the tail of the catalog.
        for (int i = 0; i < arch.removedCount(); i++) {
            Course c = matches.get((matches.size() - 1 - i + matches.size()) % matches.size());
            ShortlistCollege sc = new ShortlistCollege();
            sc.setStudent(student);
            sc.setCourse(c);
            sc.setRemoved(true);
            sc.setAt(daysAgo(today, 1 + rng.nextInt(6), rng));
            student.getShortlist().add(sc);
        }

        // Documents.
        String[] docTypes = {"SOP", "TRANSCRIPT", "PASSPORT", "IELTS"};
        for (int i = 0; i < arch.documentsCount() && i < docTypes.length; i++) {
            StudentDocument d = new StudentDocument();
            d.setStudent(student);
            d.setType(docTypes[i]);
            d.setStatus("UPLOADED");
            d.setAt(daysAgo(today, 1 + rng.nextInt(5), rng));
            student.getDocuments().add(d);
        }

        // Payments.
        for (int i = 0; i < arch.paymentsCount(); i++) {
            PaymentOrder p = new PaymentOrder();
            p.setStudent(student);
            p.setAmount(25000.0);
            p.setPurpose(i == 0 ? "COUNSELLING_FEE" : "PRIORITY_PASS");
            p.setStatus("PAID");
            p.setAt(daysAgo(today, 3 + rng.nextInt(8), rng));
            student.getPayments().add(p);
        }

        // Financing.
        if (arch.hasFinancing()) {
            EducationFinancing f = new EducationFinancing();
            f.setStudent(student);
            f.setStatus("ENQUIRED");
            f.setAmount(2500000.0);
            f.setLender("Leap Finance");
            f.setAt(daysAgo(today, 2 + rng.nextInt(6), rng));
            student.getFinancing().add(f);
        }

        // Appointments.
        if (arch.booked()) {
            AppointmentEvent appt = new AppointmentEvent();
            appt.setStudent(student);
            appt.setSlot(daysAgo(today, -2, rng)); // a couple of days in the future
            appt.setType("counselling");
            appt.setBooked(true);
            appt.setAttended(arch.attended());
            appt.setCreatedAt(daysAgo(today, 4 + rng.nextInt(6), rng));
            student.getAppointments().add(appt);
        }
    }

    private static List<Course> relevantCourses(Student student, List<Course> catalog) {
        List<Course> out = new ArrayList<>();
        String country = student.getTargetCountry();
        String course = student.getTargetCourse();
        for (Course c : catalog) {
            boolean countryOk = country == null || (c.getUniversity() != null
                    && country.equalsIgnoreCase(c.getUniversity().getCountry()));
            boolean courseOk = course == null
                    || (c.getName() != null && c.getName().toLowerCase().contains(course.toLowerCase()))
                    || (c.getDiscipline() != null && c.getDiscipline().toLowerCase()
                    .contains(course.toLowerCase()));
            if (countryOk && courseOk) {
                out.add(c);
            }
        }
        if (out.isEmpty()) {
            // fall back to country-only matches
            for (Course c : catalog) {
                if (country == null || (c.getUniversity() != null
                        && country.equalsIgnoreCase(c.getUniversity().getCountry()))) {
                    out.add(c);
                }
            }
        }
        return out;
    }

    private static java.time.Instant daysAgo(LocalDate today, int days, Random rng) {
        return today.minusDays(days).atStartOfDay(ZoneOffset.UTC).toInstant()
                .plusSeconds(rng.nextInt(86400));
    }
}
