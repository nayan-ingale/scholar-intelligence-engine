"use client";

/**
 * ExpectedConversion — the hero stat row.
 * =============================================================================
 * The first thing an exec sees: three big AnimatedNumber cards that frame the
 * opportunity in founder language — "same CAC, more revenue". No extra
 * acquisition spend; the system turns every interaction into the next best
 * action, lifting the share of THIS pipeline expected to convert.
 *
 *   Expected conversions   → expectedConversion.count
 *   Weighted conversion rate → expectedConversion.rate (%)
 *   Expected revenue        → expectedConversion.expectedRevenue (₹, optional)
 *
 * Consumes `ManagerOpportunityResponse["expectedConversion"]` only. Responsive:
 * three columns on desktop, wrapping to two then one as the viewport narrows.
 */

import * as React from "react";
import { ArrowUpRight, Sparkles, TrendingUp, Users } from "lucide-react";

import { cn } from "@/lib/utils";
import { AnimatedNumber } from "@/components/motion";
import type { ManagerOpportunityResponse } from "@/lib/types";
import { formatLakhs } from "./manager-shared";

type ExpectedConversion = ManagerOpportunityResponse["expectedConversion"];

export function ExpectedConversion({
  data,
}: {
  data: ExpectedConversion | undefined;
}) {
  const rate = clampRate(data?.rate);
  const count = Number.isFinite(data?.count) ? (data?.count as number) : 0;
  const revenue = data?.expectedRevenue;
  const hasRevenue = typeof revenue === "number" && Number.isFinite(revenue);

  return (
    <section className="relative overflow-hidden rounded-lg border border-primary/20 bg-brand-wash shadow-soft">
      {/* faint teal glow, top-right — premium, not a cliché gradient */}
      <div
        aria-hidden
        className="pointer-events-none absolute -right-20 -top-24 h-64 w-64 rounded-full bg-primary/10 blur-3xl"
      />

      <div className="relative flex flex-col gap-6 p-6 sm:p-8">
        {/* Framing line */}
        <div className="max-w-2xl">
          <div className="flex items-center gap-2">
            <span className="flex h-7 w-7 items-center justify-center rounded-lg bg-primary/15 text-primary">
              <Sparkles className="h-4 w-4" />
            </span>
            <p className="text-xs font-semibold uppercase tracking-[0.16em] text-primary">
              Expected conversion
            </p>
          </div>
          <h2 className="mt-3 text-2xl font-semibold leading-tight tracking-tight text-accent-foreground sm:text-3xl">
            Same CAC, more revenue.
          </h2>
          <p className="mt-2 text-[15px] leading-relaxed text-muted-foreground">
            No extra acquisition spend — the system turns every student
            interaction into the next best action, lifting the share of this
            pipeline expected to convert.
          </p>
        </div>

        {/* Hero stat cards */}
        <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-3">
          <StatCard
            icon={<Users className="h-4 w-4" />}
            label="Students expected to convert"
            value={
              <AnimatedNumber
                value={count}
                format={(n) => Math.round(n).toString()}
                className="tabular-nums"
              />
            }
          />
          <StatCard
            primary
            icon={<TrendingUp className="h-4 w-4" />}
            label="Weighted conversion rate"
            value={
              <span className="inline-flex items-baseline">
                <AnimatedNumber
                  value={rate}
                  format={(n) => n.toFixed(0)}
                  className="tabular-nums"
                />
                <span className="ml-0.5 text-3xl font-semibold sm:text-4xl">
                  %
                </span>
              </span>
            }
          />
          {hasRevenue ? (
            <StatCard
              icon={<ArrowUpRight className="h-4 w-4 text-success" />}
              label="Expected revenue at this pipeline"
              value={
                <AnimatedNumber
                  value={revenue as number}
                  duration={1.1}
                  format={(n) => formatLakhs(n)}
                  className="tabular-nums"
                />
              }
            />
          ) : null}
        </div>
      </div>
    </section>
  );
}

/** One big metric tile. `primary` paints the headline (conversion rate) teal. */
function StatCard({
  icon,
  label,
  value,
  primary,
}: {
  icon: React.ReactNode;
  label: string;
  value: React.ReactNode;
  primary?: boolean;
}) {
  return (
    <div
      className={cn(
        "flex flex-col gap-3 rounded-lg border bg-card/80 p-5 shadow-soft-sm backdrop-blur-sm",
        primary ? "border-primary/30" : "border-border",
      )}
    >
      <div className="flex items-center gap-2">
        <span
          className={cn(
            "flex h-7 w-7 items-center justify-center rounded-lg",
            primary ? "bg-primary/15 text-primary" : "bg-secondary text-foreground/70",
          )}
        >
          {icon}
        </span>
        <p className="text-[13px] font-medium leading-snug text-muted-foreground">
          {label}
        </p>
      </div>
      <p
        className={cn(
          "text-4xl font-semibold leading-none tracking-tight sm:text-5xl",
          primary ? "text-primary" : "text-foreground",
        )}
      >
        {value}
      </p>
    </div>
  );
}

/** Clamp a possibly-missing/odd rate into a sane 0–100 for the metric. */
function clampRate(rate: number | undefined): number {
  if (typeof rate !== "number" || !Number.isFinite(rate)) return 0;
  return Math.min(100, Math.max(0, rate));
}
