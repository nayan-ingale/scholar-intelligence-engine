"use client";

/**
 * DropoffReasons — why students stall, ranked.
 * =============================================================================
 * Wave-4 refocus: a tidy ranked list (no chart library) of the reasons students
 * drop off, biggest first. The leading reason is emphasised in deep teal with a
 * full bar; the rest sit in a softer teal so the eye lands on the top leak in
 * the funnel. Each row carries a rank, the reason, a proportional bar and count.
 *
 * Consumes `ManagerOpportunityResponse["dropoffReasons"]`.
 */

import * as React from "react";
import { ArrowDownRight } from "lucide-react";

import { Stagger, StaggerItem } from "@/components/motion";
import type { DropoffReasonItem } from "@/lib/types";
import {
  EmptyHint,
  MeterBar,
  PanelCard,
  PanelHeading,
} from "./manager-shared";

export function DropoffReasons({ items }: { items: DropoffReasonItem[] }) {
  const data = [...items]
    .filter((d) => Number.isFinite(d.count) && d.count > 0)
    .sort((a, b) => b.count - a.count);

  const max = data.reduce((m, d) => Math.max(m, d.count), 0);

  return (
    <PanelCard>
      <PanelHeading
        icon={<ArrowDownRight className="h-4 w-4" />}
        title="Drop-off reasons"
        subtitle="Where the funnel leaks — fix the top reason first"
      />

      {data.length === 0 ? (
        <EmptyHint icon={<ArrowDownRight className="h-6 w-6" />}>
          No drop-offs recorded for this date — the funnel is holding.
        </EmptyHint>
      ) : (
        <Stagger className="flex flex-col gap-4 p-5 sm:p-6">
          {data.map((entry, i) => {
            const pct = max > 0 ? (entry.count / max) * 100 : 0;
            const isTop = i === 0;
            return (
              <StaggerItem
                key={entry.reason}
                className="flex flex-col gap-1.5"
              >
                <div className="flex items-baseline justify-between gap-3 text-sm">
                  <span className="flex min-w-0 items-baseline gap-2">
                    <span className="w-4 shrink-0 text-right text-xs font-semibold tabular-nums text-muted-foreground">
                      {i + 1}
                    </span>
                    <span className="truncate font-medium text-foreground">
                      {entry.reason}
                    </span>
                  </span>
                  <span className="shrink-0 font-semibold tabular-nums text-foreground">
                    {entry.count}
                  </span>
                </div>
                <MeterBar
                  pct={pct}
                  fillClassName={isTop ? "bg-primary" : "bg-primary/40"}
                />
              </StaggerItem>
            );
          })}
        </Stagger>
      )}
    </PanelCard>
  );
}
