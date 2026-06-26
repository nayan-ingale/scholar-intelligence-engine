"use client";

/**
 * CounsellorLoad — who is carrying the pipeline, and how much of it is hot.
 * =============================================================================
 * Wave-4 refocus: clean CSS rows (no chart library). One row per counsellor,
 * sorted by active load. Each bar is scaled to the busiest desk; the hot
 * (high-intent) subset is drawn in teal and emphasised over the warm/cool
 * remainder, so a manager sees both raw load AND where the high-value attention
 * sits — and can rebalance before a hot student goes cold under a heavy desk.
 *
 * Consumes `ManagerOpportunityResponse["counsellorLoad"]`.
 */

import * as React from "react";
import { Users } from "lucide-react";

import { Avatar, AvatarFallback } from "@/components/ui/avatar";
import { Stagger, StaggerItem } from "@/components/motion";
import type { CounsellorLoadItem } from "@/lib/types";
import {
  EmptyHint,
  PanelCard,
  PanelHeading,
  initials,
} from "./manager-shared";

interface LoadRow {
  id: string;
  name: string;
  active: number;
  hot: number;
}

export function CounsellorLoad({ items }: { items: CounsellorLoadItem[] }) {
  const rows: LoadRow[] = [...items]
    .map((c) => {
      const active = Math.max(0, c.activeStudents ?? 0);
      const hot = Math.min(active, Math.max(0, c.hotStudents ?? 0));
      return { id: c.counsellorId, name: c.counsellorName, active, hot };
    })
    .sort((a, b) => b.active - a.active);

  const maxActive = rows.reduce((m, r) => Math.max(m, r.active), 0);

  return (
    <PanelCard>
      <PanelHeading
        icon={<Users className="h-4 w-4" />}
        title="Counsellor load"
        subtitle="Active students per counsellor — teal marks the hot subset"
        aside={<LoadLegend />}
      />

      {rows.length === 0 ? (
        <EmptyHint icon={<Users className="h-6 w-6" />}>
          No counsellor assignments to show for this date yet.
        </EmptyHint>
      ) : (
        <Stagger className="flex flex-col gap-4 p-5 sm:p-6">
          {rows.map((row) => {
            const activePct =
              maxActive > 0 ? (row.active / maxActive) * 100 : 0;
            const hotPct = row.active > 0 ? (row.hot / row.active) * 100 : 0;
            return (
              <StaggerItem key={row.id} className="flex flex-col gap-2">
                <div className="flex items-center gap-3">
                  <Avatar className="h-8 w-8">
                    <AvatarFallback className="text-[11px]">
                      {initials(row.name)}
                    </AvatarFallback>
                  </Avatar>
                  <p className="min-w-0 flex-1 truncate text-sm font-medium text-foreground">
                    {row.name}
                  </p>
                  <p className="shrink-0 text-sm tabular-nums text-muted-foreground">
                    <span className="font-semibold text-foreground">
                      {row.active}
                    </span>{" "}
                    active
                    {row.hot > 0 ? (
                      <>
                        {" · "}
                        <span className="font-semibold text-primary">
                          {row.hot}
                        </span>{" "}
                        hot
                      </>
                    ) : null}
                  </p>
                </div>

                {/* Load bar scaled to the busiest desk; hot subset in teal. */}
                <span
                  aria-hidden
                  className="block h-2.5 w-full overflow-hidden rounded-full bg-secondary"
                >
                  <span
                    className="flex h-full overflow-hidden rounded-full transition-[width] duration-700 ease-out"
                    style={{ width: `${Math.max(activePct, row.active > 0 ? 4 : 0)}%` }}
                  >
                    <span
                      className="h-full bg-primary"
                      style={{ width: `${hotPct}%` }}
                    />
                    <span className="h-full flex-1 bg-[hsl(var(--band-cool))]/35" />
                  </span>
                </span>
              </StaggerItem>
            );
          })}
        </Stagger>
      )}
    </PanelCard>
  );
}

function LoadLegend() {
  return (
    <div className="flex items-center gap-3 text-[11px] text-muted-foreground">
      <span className="inline-flex items-center gap-1.5">
        <span aria-hidden className="h-2.5 w-2.5 rounded-[3px] bg-primary" />
        Hot
      </span>
      <span className="inline-flex items-center gap-1.5">
        <span
          aria-hidden
          className="h-2.5 w-2.5 rounded-[3px] bg-[hsl(var(--band-cool))]/35"
        />
        Other active
      </span>
    </div>
  );
}
