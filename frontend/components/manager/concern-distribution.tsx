"use client";

/**
 * ConcernDistribution — what's holding the funnel back, by share.
 * =============================================================================
 * Wave-4 refocus: a clean, compact horizontal-bar treatment (no chart library)
 * of the financial-concern breakdown — the largest blockers to revenue, sized
 * by share. The dominant concern is called out at the top; each row shows the
 * concern, its proportional bar, count and share. Bars step through an on-brand
 * teal→sky→amber→slate ramp drawn from the design-system chart tokens.
 *
 * Consumes `ManagerOpportunityResponse["financialConcernDistribution"]`.
 */

import * as React from "react";
import { Wallet } from "lucide-react";

import { Stagger, StaggerItem } from "@/components/motion";
import type { ConcernDistributionItem } from "@/lib/types";
import {
  EmptyHint,
  MeterBar,
  PanelCard,
  PanelHeading,
  formatPercent,
} from "./manager-shared";

/**
 * On-brand categorical ramp as token-backed Tailwind fills (never raw hex):
 * teal → sky → amber → soft-teal → slate → green. Mirrors --chart-* / --band-*.
 */
const RAMP = [
  "bg-[hsl(var(--chart-1))]",
  "bg-[hsl(var(--chart-2))]",
  "bg-[hsl(var(--chart-3))]",
  "bg-[hsl(var(--band-cool))]",
  "bg-[hsl(var(--chart-5))]",
  "bg-[hsl(var(--primary))]",
] as const;

export function ConcernDistribution({
  items,
}: {
  items: ConcernDistributionItem[];
}) {
  const data = [...items]
    .filter((d) => Number.isFinite(d.count) && d.count > 0)
    .sort((a, b) => b.count - a.count);

  const total = data.reduce((sum, d) => sum + d.count, 0);
  const top = data[0];

  return (
    <PanelCard>
      <PanelHeading
        icon={<Wallet className="h-4 w-4" />}
        title="Financial concern distribution"
        subtitle="The biggest drags on conversion, by share of flagged students"
        aside={
          top ? (
            <div className="text-right">
              <p className="text-lg font-semibold leading-none tabular-nums text-foreground">
                {formatPercent(shareOf(top, total))}
              </p>
              <p className="mt-1 max-w-[12ch] truncate text-[11px] font-medium uppercase tracking-wide text-muted-foreground">
                {top.concern}
              </p>
            </div>
          ) : null
        }
      />

      {data.length === 0 ? (
        <EmptyHint icon={<Wallet className="h-6 w-6" />}>
          No financial concerns recorded across the pipeline yet.
        </EmptyHint>
      ) : (
        <Stagger className="flex flex-col gap-4 p-5 sm:p-6">
          {data.map((entry, i) => {
            const pct = shareOf(entry, total);
            return (
              <StaggerItem key={entry.concern} className="flex flex-col gap-1.5">
                <div className="flex items-baseline justify-between gap-3 text-sm">
                  <span className="truncate font-medium text-foreground">
                    {entry.concern}
                  </span>
                  <span className="flex shrink-0 items-baseline gap-2 tabular-nums">
                    <span className="text-muted-foreground">
                      {entry.count}
                    </span>
                    <span className="w-12 text-right font-semibold text-foreground">
                      {formatPercent(pct)}
                    </span>
                  </span>
                </div>
                <MeterBar pct={pct} fillClassName={RAMP[i % RAMP.length]} />
              </StaggerItem>
            );
          })}
        </Stagger>
      )}
    </PanelCard>
  );
}

/** Prefer a recomputed share off the real total; fall back to the DTO's. */
function shareOf(entry: ConcernDistributionItem, total: number): number {
  if (total > 0) return (entry.count / total) * 100;
  return Number.isFinite(entry.share) ? entry.share : 0;
}
