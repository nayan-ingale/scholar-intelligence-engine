package com.leap.sie.dto.engine;

import com.leap.sie.common.enums.BlockerType;
import com.leap.sie.common.enums.Channel;
import com.leap.sie.common.enums.Owner;
import com.leap.sie.common.enums.ReadinessBand;

import java.util.List;

/**
 * Pure output of the deterministic engine (LLD §9/§12): the engine-computed score, band,
 * the visible contributions, and the candidate blocker/owner/channel that Claude then
 * finalises. No I/O — produced by {@code DecisionEngine.evaluate} (Wave 2).
 */
public record DeterministicDecision(
        int readiness,
        ReadinessBand band,
        List<SignalContribution> contributions,
        BlockerType candidateBlocker,
        String blockerEvidence,
        Owner candidateOwner,
        Channel candidateChannel,
        // v2 engine-owned sub-scores (Spine wave). All 0–100, deterministic.
        int interest,
        int trust,
        int profileFit
) {
}
