package com.leap.sdi.controller;

import com.leap.sdi.dto.request.OutcomeRequest;
import com.leap.sdi.service.OutcomeService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Outcome + learning loop (LLD §8): {@code POST /students/{id}/outcome} → {outcome,
 * updatedDecision}. COUNSELLOR / FINANCE_COUNSELLOR (gated by {@code /students/**}).
 */
@RestController
@RequestMapping("/students/{id}")
public class OutcomeController {

    private final OutcomeService outcomeService;

    public OutcomeController(OutcomeService outcomeService) {
        this.outcomeService = outcomeService;
    }

    @PostMapping("/outcome")
    public OutcomeService.RecordResult outcome(@PathVariable String id,
                                               @Valid @RequestBody OutcomeRequest request) {
        return outcomeService.record(id, request);
    }
}
