package com.leap.sdi.dto.response;

import com.fasterxml.jackson.databind.JsonNode;

import java.util.List;

/** Explore page payload (LLD §8/§9): the applied filters + the three card lists. */
public record ExploreResponse(
        JsonNode filters,
        List<UniversityCardDto> universities,
        List<UniversityCardDto> shortlist,
        List<UniversityCardDto> compareTray
) {
}
