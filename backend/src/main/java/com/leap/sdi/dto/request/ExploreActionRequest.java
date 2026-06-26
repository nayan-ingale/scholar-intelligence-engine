package com.leap.sdi.dto.request;

import com.fasterxml.jackson.databind.JsonNode;
import jakarta.validation.constraints.NotNull;

/**
 * An explore action (LLD §8/§9). {@code payload} is a free-form JSON body whose shape
 * depends on {@code type} (e.g. {courseId} for LIKE, the filter object for FILTER).
 */
public record ExploreActionRequest(
        @NotNull ActionType type,
        JsonNode payload
) {
}
