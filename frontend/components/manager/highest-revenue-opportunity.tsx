"use client";

/**
 * HighestRevenueOpportunity — the money on the table, ranked.
 * =============================================================================
 * Founder framing: not "students", but expected revenue. The header carries the
 * total revenue at stake across the surfaced pipeline (AnimatedNumber); each row
 * ranks a student by expected revenue with a relative-size bar behind it so the
 * "where the money is" reads at a glance. Every row links to /students/{id} and
 * is a generous (≥44px) touch target.
 *
 * Consumes `ManagerOpportunityResponse["highestRevenueOpportunity"]`.
 */

import * as React from "react";
import Link from "next/link";
import { ChevronRight, CircleDollarSign } from "lucide-react";

import { Badge } from "@/components/ui/badge";
import { Stagger, StaggerItem } from "@/components/motion";
import { AnimatedNumber } from "@/components/motion";
import type { RevenueOpportunityItem } from "@/lib/types";
import {
  EmptyHint,
  PanelCard,
  PanelHeading,
  bandBadgeVariant,
  bandLabel,
  blockerLabel,
  formatLakhs,
} from "./manager-shared";

export function HighestRevenueOpportunity({
  items,
}: {
  items: RevenueOpportunityItem[];
}) {
  const ranked = [...items].sort(
    (a, b) => b.expectedRevenue - a.expectedRevenue,
  );
  const total = ranked.reduce(
    (sum, item) =>
      sum + (Number.isFinite(item.expectedRevenue) ? item.expectedRevenue : 0),
    0,
  );
  const max =
    ranked.length > 0 ? Math.max(...ranked.map((r) => r.expectedRevenue)) : 0;

  return (
    <PanelCard>
      <PanelHeading
        icon={<CircleDollarSign className="h-4 w-4" />}
        title="Highest revenue opportunity"
        subtitle="The pipeline worth the most, weighted by expected revenue"
        aside={
          ranked.length > 0 ? (
            <div className="text-right">
              <p
                className="text-lg font-semibold leading-none tabular-nums text-primary"
                title={formatLakhs(total)}
              >
                <AnimatedNumber
                  value={total}
                  duration={1.1}
                  format={(n) => formatLakhs(n)}
                />
              </p>
              <p className="mt-1 text-[11px] font-medium uppercase tracking-wide text-muted-foreground">
                at stake
              </p>
            </div>
          ) : null
        }
      />

      {ranked.length === 0 ? (
        <EmptyHint icon={<CircleDollarSign className="h-6 w-6" />}>
          No revenue opportunities surfaced for this date yet.
        </EmptyHint>
      ) : (
        <Stagger className="flex flex-col gap-1 p-3 sm:p-4">
          {ranked.map((item) => {
            const share = max > 0 ? (item.expectedRevenue / max) * 100 : 0;
            return (
              <StaggerItem key={item.studentId}>
                <Link
                  href={`/students/${item.studentId}`}
                  className="group relative flex min-h-[56px] items-center gap-3 overflow-hidden rounded-md px-3 py-3 outline-none transition-colors hover:bg-accent/40 focus-visible:bg-accent/40"
                >
                  {/* relative-size bar behind the row */}
                  <span
                    aria-hidden
                    className="absolute inset-y-0 left-0 rounded-md bg-primary/[0.07] transition-[width] duration-700 ease-out"
                    style={{ width: `${Math.max(share, 6)}%` }}
                  />
                  <div className="relative min-w-0 flex-1">
                    <p className="truncate text-sm font-medium text-foreground">
                      {item.studentName}
                    </p>
                    <p className="mt-0.5 flex items-center gap-2 text-xs text-muted-foreground">
                      <Badge
                        variant={bandBadgeVariant(item.band)}
                        className="rounded-full px-1.5 py-0 text-[10px]"
                      >
                        {bandLabel(item.band)}
                      </Badge>
                      <span className="truncate">
                        {blockerLabel(item.primaryBlocker)}
                      </span>
                    </p>
                  </div>
                  <span
                    className="relative shrink-0 text-sm font-semibold tabular-nums text-foreground"
                    title={formatLakhs(item.expectedRevenue)}
                  >
                    {formatLakhs(item.expectedRevenue)}
                  </span>
                  <ChevronRight className="relative h-4 w-4 shrink-0 text-muted-foreground/50 transition-transform group-hover:translate-x-0.5 group-hover:text-muted-foreground" />
                </Link>
              </StaggerItem>
            );
          })}
        </Stagger>
      )}
    </PanelCard>
  );
}
