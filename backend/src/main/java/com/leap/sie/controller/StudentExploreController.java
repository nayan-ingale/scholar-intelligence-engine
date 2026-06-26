package com.leap.sie.controller;

import com.leap.sie.dto.request.ExploreActionRequest;
import com.leap.sie.dto.response.ExploreResponse;
import com.leap.sie.security.CurrentUser;
import com.leap.sie.service.StudentExploreService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * Student Explore (LLD §8): {@code GET /explore} (filtered + live-reranked listing) and
 * {@code POST /explore/action} (record a behaviour signal). STUDENT role; the student id comes
 * from the JWT principal.
 */
@RestController
@RequestMapping("/explore")
public class StudentExploreController {

    private final StudentExploreService exploreService;

    public StudentExploreController(StudentExploreService exploreService) {
        this.exploreService = exploreService;
    }

    @GetMapping
    public ExploreResponse explore(@AuthenticationPrincipal CurrentUser user,
                                   @RequestParam(required = false) String country,
                                   @RequestParam(required = false) Double budget,
                                   @RequestParam(required = false) String course,
                                   @RequestParam(required = false) String degree,
                                   @RequestParam(required = false) String intake) {
        return exploreService.explore(user.principalId(), country, budget, course, degree, intake);
    }

    @PostMapping("/action")
    public Map<String, Boolean> action(@AuthenticationPrincipal CurrentUser user,
                                       @Valid @RequestBody ExploreActionRequest request) {
        exploreService.action(user.principalId(), request);
        return Map.of("insightUpdated", true);
    }
}
