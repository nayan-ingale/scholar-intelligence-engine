"use client";

/**
 * ReadinessGauge — the signature 0–100 readiness dial.
 * =============================================================================
 * A radial SVG arc whose sweep + stroke colour track the engine's readiness
 * score and band (HOT/WARM/COOL/AT_RISK). The number tweens in via the shared
 * <AnimatedNumber> so the gauge feels alive on load. Two sizes:
 *   • "sm"  — compact, for the brief QueueCard (dense, scannable)
 *   • "lg"  — prominent, for the DecisionCard hero
 *
 * Colour is token-driven (band-* via hsl(var(--…))); the track is the muted
 * surface. Accessible: exposes role="meter" with aria value text.
 */

import * as React from "react";

import { cn } from "@/lib/utils";
import { AnimatedNumber } from "@/components/motion";
import type { ReadinessBand } from "@/lib/types";
import { bandStroke, bandStyle } from "./format";

type GaugeSize = "sm" | "lg";

const DIMS: Record<
  GaugeSize,
  { box: number; stroke: number; scoreClass: string; bandClass: string }
> = {
  sm: { box: 64, stroke: 6, scoreClass: "text-lg", bandClass: "text-[9px]" },
  lg: { box: 156, stroke: 12, scoreClass: "text-5xl", bandClass: "text-xs" },
};

export interface ReadinessGaugeProps {
  /** 0–100 engine-computed readiness. */
  value: number;
  band: ReadinessBand;
  size?: GaugeSize;
  /** Show the "Hot/Warm/…" label under the number (default on lg). */
  showBandLabel?: boolean;
  className?: string;
}

export function ReadinessGauge({
  value,
  band,
  size = "sm",
  showBandLabel,
  className,
}: ReadinessGaugeProps) {
  const dims = DIMS[size];
  const clamped = Math.max(0, Math.min(100, Math.round(value)));
  const r = (dims.box - dims.stroke) / 2;
  const cx = dims.box / 2;
  const circumference = 2 * Math.PI * r;
  // Leave a small gap at the bottom so the arc reads as a dial, not a ring.
  const gap = 0.16; // 16% of the circle left open at the base
  const arcSpan = 1 - gap;
  const dash = circumference * arcSpan;
  const offset = dash * (1 - clamped / 100);
  const rotation = 90 + (gap / 2) * 360; // open gap centred at the bottom
  const stroke = bandStroke(band);
  const labelVisible = showBandLabel ?? size === "lg";

  return (
    <div
      className={cn(
        "relative inline-flex shrink-0 items-center justify-center",
        className,
      )}
      style={{ width: dims.box, height: dims.box }}
      role="meter"
      aria-valuemin={0}
      aria-valuemax={100}
      aria-valuenow={clamped}
      aria-valuetext={`${clamped} of 100, ${bandStyle(band).label}`}
    >
      <svg
        width={dims.box}
        height={dims.box}
        viewBox={`0 0 ${dims.box} ${dims.box}`}
        className="-rotate-90"
        style={{ transform: `rotate(${rotation}deg)` }}
        aria-hidden="true"
      >
        {/* Track */}
        <circle
          cx={cx}
          cy={cx}
          r={r}
          fill="none"
          stroke="hsl(var(--muted))"
          strokeWidth={dims.stroke}
          strokeLinecap="round"
          strokeDasharray={`${dash} ${circumference}`}
        />
        {/* Value arc */}
        <circle
          cx={cx}
          cy={cx}
          r={r}
          fill="none"
          stroke={stroke}
          strokeWidth={dims.stroke}
          strokeLinecap="round"
          strokeDasharray={`${dash} ${circumference}`}
          strokeDashoffset={offset}
          style={{
            transition:
              "stroke-dashoffset 900ms cubic-bezier(0.22,1,0.36,1), stroke 400ms ease",
          }}
        />
      </svg>

      <div className="absolute inset-0 flex flex-col items-center justify-center">
        <AnimatedNumber
          value={clamped}
          className={cn(
            "font-display font-semibold leading-none tabular-nums",
            dims.scoreClass,
            bandStyle(band).text,
          )}
        />
        {labelVisible && (
          <span
            className={cn(
              "mt-1 font-semibold uppercase tracking-[0.14em]",
              dims.bandClass,
              bandStyle(band).text,
            )}
          >
            {bandStyle(band).label}
          </span>
        )}
      </div>
    </div>
  );
}
