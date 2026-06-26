package com.leap.sie.controller;

import com.leap.sie.dto.response.ManagerOpportunityResponse;
import com.leap.sie.service.ManagerService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

/** Manager opportunity view (LLD §8): {@code GET /manager/opportunities?date=}. MANAGER role. */
@RestController
@RequestMapping("/manager")
public class ManagerController {

    private final ManagerService managerService;

    public ManagerController(ManagerService managerService) {
        this.managerService = managerService;
    }

    @GetMapping("/opportunities")
    public ManagerOpportunityResponse opportunities(@RequestParam(required = false)
                                                    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
                                                    LocalDate date) {
        return managerService.opportunities(date);
    }
}
