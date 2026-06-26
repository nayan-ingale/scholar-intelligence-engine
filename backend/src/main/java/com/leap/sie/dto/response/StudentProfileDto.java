package com.leap.sdi.dto.response;

import com.leap.sdi.common.enums.LeadQuality;

/** Student profile header shown on the counsellor detail view. */
public record StudentProfileDto(
        String id,
        String name,
        String email,
        String phone,
        String country,
        String preferredCourse,
        String degreeLevel,
        String intake,
        Double budgetLpa,
        LeadQuality leadQuality,
        String counsellorId,
        String counsellorName
) {
}
