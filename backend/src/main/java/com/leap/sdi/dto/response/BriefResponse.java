package com.leap.sdi.dto.response;

import java.time.LocalDate;
import java.util.List;

/** Counsellor daily brief (LLD §8/§10): yesterday's interaction count + ranked queue. */
public record BriefResponse(
        LocalDate date,
        String counsellorName,
        int interactedYesterday,
        List<DecisionSummary> queue
) {
}
