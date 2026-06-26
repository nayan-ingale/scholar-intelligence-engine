package com.leap.sie.entity;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * One line of the readiness breakdown, persisted as part of the Decision's
 * {@code contributions} JSON (e.g. "AI chat engagement" → +9). Rendered in the UI;
 * explainability is non-negotiable (LLD §12).
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class SignalContributionData {

    private String signal;
    private int points;
}
