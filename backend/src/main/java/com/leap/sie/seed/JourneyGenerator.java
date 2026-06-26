package com.leap.sie.seed;

import com.leap.sie.common.enums.Stage;
import com.leap.sie.entity.Milestone;
import com.leap.sie.entity.Student;

import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Random;

/**
 * Deterministic, seeded journey generator (LLD §20): given an archetype + a fixed RNG + the demo
 * clock's "today", emits a realistic time-ordered set of {@code Milestone}s ending at the
 * archetype's stage. Dwell times are seeded so the world is identical every run. Some milestones
 * land in "yesterday's" window so the counsellor brief's "interacted yesterday" count is non-zero.
 */
public final class JourneyGenerator {

    private JourneyGenerator() {
    }

    /** The canonical funnel path up to (and including) the archetype's stage. */
    private static final List<Stage> PATH = List.of(
            Stage.EXPLORING, Stage.SHORTLISTING, Stage.COUNSELLING, Stage.APPLICATION);

    /**
     * Attach milestones to the student for its journey. Returns the most-recent milestone instant
     * (epoch day offset handled via the demo clock) so callers can align other signals.
     *
     * @param student the student (already has its stage set)
     * @param today   the demo clock's today
     * @param rng     a seeded RNG (per-student) for deterministic dwell times
     */
    public static void generate(Student student, LocalDate today, Random rng) {
        Stage target = student.getStage();
        int targetIdx = PATH.indexOf(target);
        if (targetIdx < 0) {
            targetIdx = PATH.size() - 1; // later stages (ADMITS+) collapse to APPLICATION path end
        }

        // Walk from earliest stage to target, spacing milestones backward from "yesterday".
        // The latest milestone is yesterday so the student counts as "interacted yesterday".
        int totalDaysBack = 1; // start at yesterday for the last milestone
        long[] daysBack = new long[targetIdx + 1];
        for (int i = targetIdx; i >= 0; i--) {
            daysBack[i] = totalDaysBack;
            totalDaysBack += 3 + rng.nextInt(6); // 3–8 day dwell between stages
        }

        for (int i = 0; i <= targetIdx; i++) {
            Stage stage = PATH.get(i);
            Milestone m = new Milestone();
            m.setStudent(student);
            m.setStage(stage);
            m.setLabel(milestoneLabel(stage));
            m.setAt(today.minusDays(daysBack[i]).atStartOfDay(ZoneOffset.UTC).toInstant()
                    .plusSeconds(rng.nextInt(86400)));
            student.getMilestones().add(m);
        }
    }

    private static String milestoneLabel(Stage stage) {
        return switch (stage) {
            case EXPLORING -> "Started exploring universities";
            case SHORTLISTING -> "Began shortlisting colleges";
            case COUNSELLING -> "Entered counselling";
            case APPLICATION -> "Started the application phase";
            default -> "Reached " + stage.name();
        };
    }
}
