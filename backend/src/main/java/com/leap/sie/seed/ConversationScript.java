package com.leap.sie.seed;

import com.leap.sie.entity.ChatConversation;
import com.leap.sie.entity.ChatMessage;
import com.leap.sie.entity.Student;
import com.leap.sie.entity.StudentInsight;
import com.leap.sie.seed.Archetype.ScriptedSignals;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Writes an authored transcript (LLD §20) into a {@code ChatConversation} + ordered
 * {@code ChatMessage}s, and seeds the {@code StudentInsight} (exploration fields + the scripted
 * conversation signals). Transcript content + the seeded signals are demo data, exactly like the
 * journey — they are <em>replaced</em> by REAL Claude extraction at pre-warm when an API key is
 * present; they are never "mocked reasoning".
 */
public final class ConversationScript {

    private ConversationScript() {
    }

    /** Build the conversation + its messages for the student. The seeder persists the result. */
    public static ChatConversation buildConversation(Student student, Archetype arch, LocalDate today,
                                                     Random rng) {
        ChatConversation conv = new ChatConversation();
        conv.setStudent(student);
        Instant start = today.minusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant()
                .plusSeconds(rng.nextInt(40000));
        conv.setStartedAt(start);

        List<ChatMessage> msgs = new ArrayList<>();
        int seq = 1;
        Instant at = start;
        for (Archetype.Turn turn : arch.transcript()) {
            ChatMessage m = new ChatMessage();
            m.setConversation(conv);
            m.setRole(turn.role());
            m.setContent(turn.content());
            m.setSeq(seq++);
            at = at.plusSeconds(60 + rng.nextInt(180));
            m.setAt(at);
            // Per-turn control on the last assistant row reflects the scripted recommendation.
            if ("ASSISTANT".equals(turn.role())) {
                // Left null here; the live pre-warm extraction (when keyed) sets richer controls
                // on the actual advisor turns. Seeded transcript rows carry the content only.
            }
            msgs.add(m);
        }
        conv.getMessages().addAll(msgs);
        return conv;
    }

    /** Seed the singleton insight: exploration fields + the scripted conversation-signal profile. */
    public static StudentInsight seedInsight(Student student, Archetype arch, LocalDate today,
                                             Random rng) {
        StudentInsight in = new StudentInsight();
        in.setStudent(student);

        // Exploration fields.
        in.setSelectedCountry(arch.targetCountry());
        in.setBudgetLpa(arch.budgetLpa());
        in.setPreferredCourse(arch.targetCourse());
        in.setDegreeLevel(arch.degreeLevel());
        in.setIntake("Fall 2026");
        in.setFiltersApplied(repeat("{\"country\":\"" + arch.targetCountry() + "\"}", arch.filtersCount()));
        in.setUniversitiesViewed(synthIds("u-view", arch.viewedCount()));
        in.setUniversitiesCompared(synthIds("u-comp", arch.comparedCount()));
        in.setUniversitiesRemoved(synthIds("u-rem", arch.removedCount()));
        in.setTimeSpentSec(120 + rng.nextInt(600));

        // Scripted conversation signals (demo data; replaced by live extraction when keyed).
        ScriptedSignals s = arch.scriptedSignals();
        in.setScholarshipInterest(s.scholarshipInterest());
        in.setFinancialConcern(s.financialConcern());
        in.setRoiConcern(s.roiConcern());
        in.setVisaConcern(s.visaConcern());
        in.setPlacementConcern(s.placementConcern());
        in.setCountryConcern(s.countryConcern());
        in.setCourseFitConcern(s.courseFitConcern());
        in.setCountryPreference(s.countryPreference());
        in.setCoursePreference(s.coursePreference());
        in.setTrustLevel(s.trustLevel());
        in.setConfidenceLevel(s.confidenceLevel());
        in.setEngagementLevel(s.engagementLevel());
        in.setConversationSummary(s.conversationSummary());

        // Authored student profile (DEMO-MODE intelligence extension; demo data, like the journey —
        // replaced/merged by live extraction at pre-warm when an API key is present).
        in.setProfile(arch.scriptedProfile());
        // "Interacted yesterday" → set updatedAt within yesterday's window.
        in.setUpdatedAt(today.minusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant()
                .plusSeconds(rng.nextInt(80000)));
        return in;
    }

    private static List<String> synthIds(String prefix, int n) {
        List<String> out = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            out.add(prefix + "-" + i);
        }
        return out;
    }

    private static List<String> repeat(String value, int n) {
        List<String> out = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            out.add(value);
        }
        return out;
    }
}
