package com.leap.sdi.dto.llm;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonPropertyDescription;

/**
 * The student's study-abroad profile, built up NATURALLY from the advisor conversation
 * (DEMO-MODE intelligence extension). Every field is NULLABLE — a {@code null} (or empty
 * string) means "Unknown / not yet shared". The advisor extracts and merges this every turn;
 * {@code AdvisorService} merges the new turn's non-null fields into the stored profile
 * (non-null wins). Persisted on {@code StudentInsight} as an additive JSON column and surfaced
 * (with the human labels of still-null fields) in {@code AdvisorSignalsDigest} to drive the FE
 * live Student Profile panel.
 *
 * <p>This is a structured-output sub-record nested in {@link AdvisorTurnResult} (same mechanism
 * as {@link ConversationSignals}); the gateway returns it as part of the advisor JSON and Jackson
 * parses it. The advisor NEVER interrogates — it asks for at most ONE missing high-value field when
 * natural, and never presents a form. Tolerant of unknown keys.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record StudentProfile(
        @JsonPropertyDescription("Undergraduate graduation year if stated, else null.")
        Integer graduationYear,
        @JsonPropertyDescription("Undergraduate degree (e.g. 'B.Tech CSE', 'B.Com'), else null.")
        String degree,
        @JsonPropertyDescription("Academic score as stated (e.g. '8.4 CGPA', '78%'), else null.")
        String percentageOrCgpa,
        @JsonPropertyDescription("Number of academic backlogs if mentioned, else null.")
        Integer backlogs,
        @JsonPropertyDescription("Education gap in years if mentioned, else null.")
        Integer educationGapYears,
        @JsonPropertyDescription("Budget in lakhs per annum (LPA) if stated, else null.")
        Integer budgetLpa,
        @JsonPropertyDescription("Preferred destination country if stated, else null.")
        String countryPreference,
        @JsonPropertyDescription("Preferred course/field if stated, else null.")
        String preferredCourse,
        @JsonPropertyDescription("Target intake (e.g. 'Fall 2026') if stated, else null.")
        String intake,
        @JsonPropertyDescription("Career goal / target role if stated, else null.")
        String careerGoal,
        @JsonPropertyDescription("Why they want to study abroad — their motivation — if expressed, else null.")
        String motivation,
        @JsonPropertyDescription("English test taken or planned: IELTS | PTE | DET | NONE | UNKNOWN (as a string).")
        String englishTest,
        @JsonPropertyDescription("English test score if stated (e.g. '7.0', '110'), else null.")
        String englishTestScore,
        @JsonPropertyDescription("How flexible they are on country/course/budget if expressed, else null.")
        String flexibility,
        @JsonPropertyDescription("A dream/reach university if named, else null.")
        String dreamUniversity
) {

    /**
     * Merge a freshly-extracted profile into an existing one — NON-NULL WINS. Each field takes the
     * incoming value when present (non-null, and non-blank for strings), else keeps the stored one.
     * So the profile only ever grows/refines as the conversation progresses; a turn that doesn't
     * re-mention a field never erases it. Either argument may be null.
     */
    public static StudentProfile merge(StudentProfile stored, StudentProfile incoming) {
        if (stored == null) {
            return incoming;
        }
        if (incoming == null) {
            return stored;
        }
        return new StudentProfile(
                pick(stored.graduationYear(), incoming.graduationYear()),
                pick(stored.degree(), incoming.degree()),
                pick(stored.percentageOrCgpa(), incoming.percentageOrCgpa()),
                pick(stored.backlogs(), incoming.backlogs()),
                pick(stored.educationGapYears(), incoming.educationGapYears()),
                pick(stored.budgetLpa(), incoming.budgetLpa()),
                pick(stored.countryPreference(), incoming.countryPreference()),
                pick(stored.preferredCourse(), incoming.preferredCourse()),
                pick(stored.intake(), incoming.intake()),
                pick(stored.careerGoal(), incoming.careerGoal()),
                pick(stored.motivation(), incoming.motivation()),
                pick(stored.englishTest(), incoming.englishTest()),
                pick(stored.englishTestScore(), incoming.englishTestScore()),
                pick(stored.flexibility(), incoming.flexibility()),
                pick(stored.dreamUniversity(), incoming.dreamUniversity())
        );
    }

    private static <T> T pick(T stored, T incoming) {
        if (incoming == null) {
            return stored;
        }
        if (incoming instanceof String s && s.isBlank()) {
            return stored;
        }
        return incoming;
    }
}
