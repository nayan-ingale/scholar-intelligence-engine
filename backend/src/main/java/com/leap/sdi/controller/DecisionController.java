package com.leap.sdi.controller;

import com.leap.sdi.common.ApiException;
import com.leap.sdi.config.DemoClock;
import com.leap.sdi.dto.response.AiBriefResponse;
import com.leap.sdi.dto.response.DecisionResponse;
import com.leap.sdi.entity.AiBriefData;
import com.leap.sdi.entity.Decision;
import com.leap.sdi.service.AiBriefService;
import com.leap.sdi.service.DecisionMapper;
import com.leap.sdi.service.DecisionService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Counsellor decision + AI Brief (LLD §8):
 * <ul>
 *   <li>{@code GET  /students/{id}/decision} — the snapshot (compute if missing)</li>
 *   <li>{@code POST /students/{id}/decision/recompute} — fresh live recompute</li>
 *   <li>{@code GET  /students/{id}/ai-brief} — the AI Brief (compute if missing)</li>
 * </ul>
 * COUNSELLOR / FINANCE_COUNSELLOR (gated by {@code /students/**}).
 */
@RestController
@RequestMapping("/students/{id}")
public class DecisionController {

    private final DecisionService decisionService;
    private final AiBriefService aiBriefService;
    private final DemoClock clock;

    public DecisionController(DecisionService decisionService, AiBriefService aiBriefService,
                              DemoClock clock) {
        this.decisionService = decisionService;
        this.aiBriefService = aiBriefService;
        this.clock = clock;
    }

    @GetMapping("/decision")
    public DecisionResponse decision(@PathVariable String id) {
        Decision d = decisionService.getOrComputeDecision(id, clock.today());
        return DecisionMapper.toResponse(d);
    }

    @PostMapping("/decision/recompute")
    public DecisionResponse recompute(@PathVariable String id) {
        Decision d = decisionService.recompute(id, clock.today());
        return DecisionMapper.toResponse(d);
    }

    @GetMapping("/ai-brief")
    public AiBriefResponse aiBrief(@PathVariable String id) {
        AiBriefData data = aiBriefService.getOrPrepare(id, clock.today());
        if (data == null) {
            // No-key path: brief computes live once a key is set. Return 404 so the FE can show
            // an empty state rather than a fabricated brief.
            throw ApiException.notFound("AI Brief not available yet (computes live once ANTHROPIC_API_KEY is set).");
        }
        // Stamp "Prepared {time}" from the decision's compute time, mirroring StudentReadTx so the
        // standalone-brief fallback path matches the embedded brief on GET /students/{id}.
        Decision decision = decisionService.getOrComputeDecision(id, clock.today());
        return DecisionMapper.toBriefResponse(id, data, decision != null ? decision.getCreatedAt() : null);
    }

    @PostMapping("/ai-brief/recompute")
    public AiBriefResponse recomputeBrief(@PathVariable String id) {
        AiBriefData data = aiBriefService.prepare(id, clock.today());
        if (data == null) {
            throw ApiException.notFound("AI Brief not available (ANTHROPIC_API_KEY not set).");
        }
        Decision decision = decisionService.getOrComputeDecision(id, clock.today());
        return DecisionMapper.toBriefResponse(id, data, decision != null ? decision.getCreatedAt() : null);
    }
}
