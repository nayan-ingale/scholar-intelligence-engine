"use client";

/**
 * ContributionBreakdown — the explainable "why this score" panel.
 * =============================================================================
 * Renders the engine's per-signal `SignalContribution[]` as signed lines, each
 * with a proportional bar so the magnitude reads instantly:
 *   "Counselling stage        +22"  (teal, pushing readiness up)
 *   "Paid priority pass       +14"
 *   "Financial concern (chat) −7"   (risk, pulling readiness down)
 *
 * This explainability is REQUIRED (LLD §12 — "Contributions rendered in the UI…
 * Explainability non-negotiable"). The 0–100 score is always the engine's; this
 * panel makes the deterministic math legible to the counsellor.
 *
 * Bars are scaled against the largest |points| in the set so the strongest
 * driver fills the track. Positive → primary token; negative → risk token.
 */

import * as React from "react";
import { TrendingDown, TrendingUp } from "lucide-react";

import { cn } from "@/lib/utils";
import type { SignalContribution } from "@/lib/types";

export interface ContributionBreakdownProps {
  contributions: SignalContribution[];
  className?: string;
}

export function ContributionBreakdown({
  contributions,
  className,
}: ContributionBreakdownProps) {
  if (!contributions || contributions.length === 0) {
    return (
      <p className={cn("text-sm text-muted-foreground", className)}>
        No signal contributions available for this snapshot yet.
      </p>
    );
  }

  // Sort strongest-magnitude first so the biggest drivers lead.
  const sorted = [...contributions].sort(
    (a, b) => Math.abs(b.points) - Math.abs(a.points),
  );
  const maxAbs = Math.max(...sorted.map((c) => Math.abs(c.points)), 1);

  const positiveTotal = sorted
    .filter((c) => c.points > 0)
    .reduce((sum, c) => sum + c.points, 0);
  const negativeTotal = sorted
    .filter((c) => c.points < 0)
    .reduce((sum, c) => sum + c.points, 0);

  return (
    <div className={cn("space-y-2.5", className)}>
      <ul className="space-y-2.5">
        {sorted.map((c, i) => {
          const positive = c.points >= 0;
          const widthPct = Math.max(
            6,
            Math.round((Math.abs(c.points) / maxAbs) * 100),
          );
          return (
            <li
              key={`${c.signal}-${i}`}
              className="grid grid-cols-[1fr_auto] items-center gap-x-3 gap-y-1"
            >
              <span className="truncate text-sm text-foreground/90">
                {c.signal}
              </span>
              <span
                className={cn(
                  "justify-self-end font-mono text-sm font-semibold tabular-nums",
                  positive ? "text-primary" : "text-band-risk",
                )}
              >
                {positive ? "+" : "−"}
                {Math.abs(c.points)}
              </span>
              <div
                className="col-span-2 h-1.5 overflow-hidden rounded-full bg-muted"
                aria-hidden
              >
                <div
                  className={cn(
                    "h-full rounded-full transition-[width] duration-700 ease-out",
                    positive ? "bg-primary" : "bg-band-risk",
                  )}
                  style={{ width: `${widthPct}%` }}
                />
              </div>
            </li>
          );
        })}
      </ul>

      {/* Net summary of pushes vs pulls */}
      <div className="flex items-center justify-between border-t border-border pt-2.5 text-xs">
        <span className="text-muted-foreground">Net signal effect</span>
        <span className="flex items-center gap-3 font-mono font-semibold tabular-nums">
          <span className="text-primary">+{positiveTotal}</span>
          {negativeTotal < 0 && (
            <span className="text-band-risk">−{Math.abs(negativeTotal)}</span>
          )}
        </span>
      </div>
    </div>
  );
}

/* ===========================================================================
 * RankingTransparency — the same engine `SignalContribution[]`, reframed as the
 * counsellor's question: "why is this student ranked where they are?" Positive
 * contributions become "Priority increased because…"; negatives become
 * "Priority decreased because…". This is the literal explanation of the rank —
 * straight from the deterministic engine, no narrative layer in between.
 * ======================================================================== */

export interface RankingTransparencyProps {
  contributions: SignalContribution[];
  className?: string;
}

export function RankingTransparency({
  contributions,
  className,
}: RankingTransparencyProps) {
  if (!contributions || contributions.length === 0) {
    return (
      <p className={cn("text-sm text-muted-foreground", className)}>
        No ranking signals available for this snapshot yet.
      </p>
    );
  }

  // Strongest driver first within each group so the headline reason leads.
  const byMagnitude = (a: SignalContribution, b: SignalContribution) =>
    Math.abs(b.points) - Math.abs(a.points);
  const increased = contributions
    .filter((c) => c.points > 0)
    .sort(byMagnitude);
  const decreased = contributions
    .filter((c) => c.points < 0)
    .sort(byMagnitude);

  return (
    <div className={cn("grid gap-3 sm:grid-cols-2", className)}>
      <RankGroup
        title="Priority increased because"
        icon={TrendingUp}
        accent="text-success"
        markerClass="bg-success"
        items={increased}
        emptyHint="No signals are lifting this student's priority yet."
      />
      <RankGroup
        title="Priority decreased because"
        icon={TrendingDown}
        accent="text-band-risk"
        markerClass="bg-band-risk"
        items={decreased}
        emptyHint="Nothing is currently holding this student back."
      />
    </div>
  );
}

function RankGroup({
  title,
  icon: Icon,
  accent,
  markerClass,
  items,
  emptyHint,
}: {
  title: string;
  icon: typeof TrendingUp;
  accent: string;
  markerClass: string;
  items: SignalContribution[];
  emptyHint: string;
}) {
  return (
    <div className="rounded-lg border border-border bg-background/60 p-3.5">
      <p
        className={cn(
          "flex items-center gap-1.5 text-xs font-semibold uppercase tracking-wide",
          accent,
        )}
      >
        <Icon className="h-3.5 w-3.5 shrink-0" aria-hidden />
        {title}
      </p>
      {items.length === 0 ? (
        <p className="mt-2 text-xs leading-snug text-muted-foreground">
          {emptyHint}
        </p>
      ) : (
        <ul className="mt-2 space-y-1.5">
          {items.map((c, i) => (
            <li
              key={`${c.signal}-${i}`}
              className="flex items-start justify-between gap-2 text-sm leading-snug"
            >
              <span className="flex items-start gap-2 text-foreground/90">
                <span
                  className={cn(
                    "mt-1.5 h-1.5 w-1.5 shrink-0 rounded-full",
                    markerClass,
                  )}
                  aria-hidden
                />
                {c.signal}
              </span>
              <span
                className={cn(
                  "shrink-0 font-mono text-xs font-semibold tabular-nums",
                  accent,
                )}
              >
                {c.points > 0 ? "+" : "−"}
                {Math.abs(c.points)}
              </span>
            </li>
          ))}
        </ul>
      )}
    </div>
  );
}
