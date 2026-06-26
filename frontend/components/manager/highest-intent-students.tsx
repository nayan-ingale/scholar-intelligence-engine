"use client";

/**
 * HighestIntentStudents — the ranked "who to act on first" list.
 * =============================================================================
 * The intent leaderboard: students sorted by engine readiness, each row showing
 * name, readiness (0–100 + band), primary blocker and recommended owner. Every
 * row links to /students/{id} so a manager can drop straight into the detail.
 * Rows are generous (≥44px touch targets) and read as clean executive cards.
 *
 * Consumes `ManagerOpportunityResponse["highestIntent"]` (DecisionSummary[]).
 */

import * as React from "react";
import Link from "next/link";
import { ChevronRight, Flame } from "lucide-react";

import { Badge } from "@/components/ui/badge";
import { Avatar, AvatarFallback } from "@/components/ui/avatar";
import { Stagger, StaggerItem } from "@/components/motion";
import type { DecisionSummary } from "@/lib/types";
import {
  EmptyHint,
  MeterBar,
  PanelCard,
  PanelHeading,
  bandBadgeVariant,
  bandLabel,
  blockerLabel,
  initials,
  ownerLabel,
} from "./manager-shared";

export function HighestIntentStudents({
  students,
}: {
  students: DecisionSummary[];
}) {
  const ranked = [...students].sort((a, b) => b.readiness - a.readiness);

  return (
    <PanelCard>
      <PanelHeading
        icon={<Flame className="h-4 w-4" />}
        title="Highest-intent students"
        subtitle="Where the readiness is, right now — act on these first"
        aside={
          ranked.length > 0 ? (
            <Badge variant="secondary" className="rounded-full tabular-nums">
              {ranked.length}
            </Badge>
          ) : null
        }
      />

      {ranked.length === 0 ? (
        <EmptyHint icon={<Flame className="h-6 w-6" />}>
          No high-intent students surfaced for this date yet.
        </EmptyHint>
      ) : (
        <Stagger className="divide-y divide-border">
          {ranked.map((s, i) => (
            <StaggerItem key={s.studentId}>
              <Link
                href={`/students/${s.studentId}`}
                className="group flex min-h-[64px] items-center gap-3 px-5 py-3.5 outline-none transition-colors hover:bg-accent/40 focus-visible:bg-accent/40 sm:px-6"
              >
                <span className="w-4 shrink-0 text-right text-sm font-semibold tabular-nums text-muted-foreground">
                  {i + 1}
                </span>
                <Avatar className="h-9 w-9">
                  <AvatarFallback className="text-xs">
                    {initials(s.studentName)}
                  </AvatarFallback>
                </Avatar>

                <div className="min-w-0 flex-1">
                  <div className="flex items-center gap-2">
                    <p className="truncate text-sm font-medium text-foreground">
                      {s.studentName}
                    </p>
                    <Badge
                      variant={bandBadgeVariant(s.band)}
                      className="shrink-0 rounded-full px-1.5 py-0 text-[10px]"
                    >
                      {bandLabel(s.band)}
                    </Badge>
                  </div>
                  <p className="mt-0.5 flex flex-wrap items-center gap-x-2 gap-y-0.5 text-xs text-muted-foreground">
                    <span>{blockerLabel(s.primaryBlocker)}</span>
                    <span aria-hidden className="text-border">
                      ·
                    </span>
                    <span>{ownerLabel(s.recommendedOwner)}</span>
                  </p>
                </div>

                <Readiness value={s.readiness} />

                <ChevronRight className="h-4 w-4 shrink-0 text-muted-foreground/50 transition-transform group-hover:translate-x-0.5 group-hover:text-muted-foreground" />
              </Link>
            </StaggerItem>
          ))}
        </Stagger>
      )}
    </PanelCard>
  );
}

/** Compact readiness chip: the 0–100 number over a thin track. */
function Readiness({ value }: { value: number }) {
  const pct = Math.min(100, Math.max(0, Math.round(value)));
  return (
    <div className="hidden w-16 shrink-0 flex-col items-end gap-1 sm:flex">
      <span className="text-sm font-semibold tabular-nums text-foreground">
        {pct}
      </span>
      <MeterBar pct={pct} className="h-1" minVisible={4} />
    </div>
  );
}
