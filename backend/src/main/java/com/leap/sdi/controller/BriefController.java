package com.leap.sdi.controller;

import com.leap.sdi.dto.response.BriefResponse;
import com.leap.sdi.security.CurrentUser;
import com.leap.sdi.service.BriefService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

/** Counsellor Daily Brief (LLD §8): {@code GET /brief?date=}. COUNSELLOR / FINANCE_COUNSELLOR. */
@RestController
@RequestMapping("/brief")
public class BriefController {

    private final BriefService briefService;

    public BriefController(BriefService briefService) {
        this.briefService = briefService;
    }

    @GetMapping
    public BriefResponse brief(@AuthenticationPrincipal CurrentUser user,
                               @RequestParam(required = false)
                               @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return briefService.brief(user.principalId(), date);
    }
}
