package com.leap.sie.dto.response;

import java.time.Instant;

/** One item on the student timeline — the computed union of signals + chat turns + booking. */
public record TimelineItem(
        String type,
        String label,
        Instant at
) {
}
