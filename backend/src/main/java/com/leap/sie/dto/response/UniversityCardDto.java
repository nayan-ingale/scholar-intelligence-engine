package com.leap.sie.dto.response;

/**
 * A university/course card in the explore listing. The university + course details are nested
 * (per FE contract) so the card maps 1:1 to {@code UniversityCard} in {@code lib/types.ts}.
 * {@code highlighted} marks an AI-surfaced card; {@code rankReason} explains why it ranks where
 * it does.
 */
public record UniversityCardDto(
        String id,
        UniversityRef university,
        CourseRef course,
        boolean highlighted,
        String rankReason,
        boolean liked,
        boolean shortlisted,
        Boolean inCompareTray,
        Double matchScore
) {

    /** Nested university reference. */
    public record UniversityRef(
            String id,
            String name,
            String country,
            String location,
            Integer ranking,
            String logoUrl
    ) {
    }

    /** Nested course reference for the card's representative/matched course. */
    public record CourseRef(
            String id,
            String universityId,
            String name,
            String degreeLevel,
            Double tuitionPerYear,
            String currency,
            Integer durationMonths,
            String intake
    ) {
    }
}
