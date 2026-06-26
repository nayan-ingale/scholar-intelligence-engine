"use client";

/**
 * OvernightInsights — "Today's AI Insights" hero for the Daily Brief.
 * =============================================================================
 * Sits at the top of /brief and frames the morning as if the platform analysed
 * yesterday's behaviour overnight. It is NOT new data: every line is a count
 * rolled up from today's ranked queue (the engine's band + blocker reads) plus
 * the real `interactedYesterday` figure from the brief. See `overnightDigest`.
 *
 * Premium + calm: a single bordered hero with a soft brand wash, a one-line
 * framing, then a responsive grid of count-led insight tiles. Each tile reads
 * "{n} students {are ready to convert}" so the counsellor grasps the shape of
 * the day in five seconds — Decision Intelligence, not a task list.
 */

import * as React from "react";
import { Sparkles } from "lucide-react";

import { cn } from "@/lib/utils";
import { AnimatedNumber, FadeIn } from "@/components/motion";
import type { DecisionSummary } from "@/lib/types";
import { intelToneClasses, overnightDigest } from "./intelligence";

export interface OvernightInsightsProps {
  queue: DecisionSummary[];
  interactedYesterday: number;
  className?: string;
}

export function OvernightInsights({
  queue,
  interactedYesterday,
  className,
}: OvernightInsightsProps) {
  const digest = React.useMemo(
    () => overnightDigest(queue, interactedYesterday),
    [queue, interactedYesterday],
  );

  // Nothing flagged → the brief already shows its own "all caught up" empty
  // state; don't render a hollow insights hero above it.
  if (digest.flagged === 0) return null;

  return (
    <FadeIn>
      <section
        className={cn(
          "relative overflow-hidden rounded-xl border border-primary/20 bg-brand-wash shadow-soft",
          className,
        )}
        aria-label="Today's AI insights"
      >
        {/* faint teal glow, top-right — premium, not a cliché gradient */}
        <div
          aria-hidden
          className="pointer-events-none absolute -right-24 -top-24 h-64 w-64 rounded-full bg-primary/10 blur-3xl"
        />

        <div className="relative flex flex-col gap-5 p-5 sm:p-6">
          {/* Framing line */}
          <div className="flex items-start gap-3">
            <span className="mt-0.5 flex h-8 w-8 shrink-0 items-center justify-center rounded-lg bg-primary/15 text-primary">
              <Sparkles className="h-4 w-4" aria-hidden />
            </span>
            <div className="min-w-0">
              <p className="text-xs font-semibold uppercase tracking-[0.16em] text-primary">
                Today&rsquo;s AI Insights
              </p>
              <p className="mt-1 text-[15px] leading-relaxed text-muted-foreground">
                Overnight, the engine reviewed yesterday&rsquo;s activity —{" "}
                <span className="font-semibold text-foreground">
                  <AnimatedNumber
                    value={digest.interacted}
                    className="tabular-nums"
                  />{" "}
                  {digest.interacted === 1 ? "student" : "students"} interacted
                </span>{" "}
                — and flagged{" "}
                <span className="font-semibold text-foreground">
                  {digest.flagged}
                </span>{" "}
                for your attention. Here&rsquo;s how today shapes up.
              </p>
            </div>
          </div>

          {/* Insight tiles */}
          <ul className="grid grid-cols-1 gap-2.5 sm:grid-cols-2 lg:grid-cols-3">
            {digest.lines.map((line) => {
              const tone = intelToneClasses(line.tone);
              const Icon = line.icon;
              return (
                <li
                  key={line.key}
                  className="flex items-center gap-3 rounded-lg border border-border/70 bg-card/80 px-3.5 py-2.5 shadow-soft-sm backdrop-blur-sm"
                >
                  <span
                    className={cn(
                      "flex h-8 w-8 shrink-0 items-center justify-center rounded-lg",
                      tone.chip,
                    )}
                  >
                    <Icon className="h-4 w-4" aria-hidden />
                  </span>
                  <p className="text-sm leading-snug text-foreground">
                    <span
                      className={cn(
                        "font-display text-base font-semibold tabular-nums",
                        tone.text,
                      )}
                    >
                      {line.count}
                    </span>{" "}
                    <span className="text-muted-foreground">
                      {line.count === 1 ? "student" : "students"} {line.label}
                    </span>
                  </p>
                </li>
              );
            })}
          </ul>
        </div>
      </section>
    </FadeIn>
  );
}
