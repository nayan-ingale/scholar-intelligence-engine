package com.leap.sie.controller;

import com.leap.sie.dto.request.InjectRequest;
import com.leap.sie.service.SimulationService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.Map;

/**
 * Demo simulation controls (LLD §8): {@code POST /sim/advance-day} and {@code POST /sim/inject}.
 * Public (so the demo presenter can drive them without a token).
 */
@RestController
@RequestMapping("/sim")
public class SimulationController {

    private final SimulationService simulationService;

    public SimulationController(SimulationService simulationService) {
        this.simulationService = simulationService;
    }

    @PostMapping("/advance-day")
    public Map<String, LocalDate> advanceDay() {
        return Map.of("newDate", simulationService.advanceDay());
    }

    @PostMapping("/inject")
    public SimulationService.InjectResult inject(@Valid @RequestBody InjectRequest request) {
        return simulationService.inject(request);
    }
}
