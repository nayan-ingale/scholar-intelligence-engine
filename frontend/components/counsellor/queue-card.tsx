"use client";

/**
 * QueueCard — one ranked, flagged student in the Daily Action Brief.
 * =============================================================================
 * Dense + scannable, but it now tells the counsellor WHY, not just WHAT. Each
 * row carries: rank, name, a compact ReadinessGauge, a business-language status
 * ("Ready to convert" / "Needs attention"), a compact "⚠ Why this student?"
 * rationale, opportunity framing (conversion · urgency · effort), the one-line
 * next best action, and the recommended owner/channel. The whole row links to
 * /students/{id}.
 *
 * Data source: `DecisionSummary` (LLD §9). The summary is intentionally lean —
 * it carries no per-signal breakdown — so the "why" + opportunity reads are
 * INTERPRETATIONS of the band / blocker / owner the engine already produced
 * (see ./intelligence). Nothing is fabricated: the full signed contribution
 * breakdown lives on the student's Decision Intelligence view.
 */

import * as React from "react";
import Link from "next/link";
import { ArrowUpRight } from "lucide-react";

import { cn } from "@/lib/utils";
import type { Channel, DecisionSummary } from "@/lib/types";
import { ReadinessGauge } from "./readiness-gauge";
import { MetaChip } from "./meta-chip";
import {
  bandStyle,
  channelStyle,
  ownerStyle,
} from "./format";
import {
  businessStatus,
  intelToneClasses,
  opportunityRead,
  whyThisStudent,
} from "./intelligence";

/** Display-only channel hint inferred from the recommended owner. */
function ownerChannelHint(owner: DecisionSummary["recommendedOwner"]): Channel {
  switch (owner) {
    case "AI_AGENT":
      return "AI_CALL";
    case "FINANCE_COUNSELLOR":
    case "COUNSELLOR":
    default:
      return "CALL";
  }
}

export interface QueueCardProps {
  item: DecisionSummary;
  /** 1-based position in the ranked queue. */
  rank: number;
}

export function QueueCard({ item, rank }: QueueCardProps) {
  const band = bandStyle(item.band);
  const owner = ownerStyle(item.recommendedOwner);
  const channel = channelStyle(ownerChannelHint(item.recommendedOwner));

  const status = businessStatus(item);
  const StatusIcon = status.icon;
  const statusTone = intelToneClasses(status.tone);

  const why = whyThisStudent(item).slice(0, 3);
  const opportunities = opportunityRead(item);

  return (
    <Link
      href={`/students/${item.studentId}`}
      className={cn(
        "group relative flex items-stretch gap-4 rounded-lg border border-border bg-card p-4 shadow-soft-sm",
        "transition-all hover:-translate-y-0.5 hover:border-primary/30 hover:shadow-soft",
        "focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring focus-visible:ring-offset-2",
      )}
    >
      {/* Rank + readiness gauge rail */}
      <div className="flex flex-col items-center gap-1.5 pt-0.5">
        <span
          className={cn(
            "flex h-6 w-6 items-center justify-center rounded-full text-xs font-semibold tabular-nums",
            band.chip,
          )}
        >
          {rank}
        </span>
        <ReadinessGauge value={item.readiness} band={item.band} size="sm" />
      </div>

      {/* Body */}
      <div className="min-w-0 flex-1">
        {/* Identity + business status */}
        <div className="flex flex-wrap items-center gap-2">
          <p className="truncate font-display text-[15px] font-semibold text-foreground">
            {item.studentName}
          </p>
          <span
            className={cn(
              "inline-flex items-center gap-1 rounded-full px-2 py-0.5 text-[10px] font-semibold uppercase tracking-wide",
              statusTone.chip,
            )}
          >
            <StatusIcon className="h-3 w-3" aria-hidden />
            {status.label}
          </span>
          <span
            className={cn(
              "inline-flex items-center gap-1 rounded-full px-2 py-0.5 text-[10px] font-medium",
              band.chip,
            )}
          >
            <band.icon className="h-3 w-3" aria-hidden />
            {band.label}
          </span>
        </div>

        {/* Why this student? — the compact rationale */}
        <div className="mt-2.5 rounded-md border border-border/70 bg-muted/30 px-3 py-2">
          <p className="flex items-center gap-1.5 text-[11px] font-semibold uppercase tracking-wide text-muted-foreground">
            <span aria-hidden>⚠</span> Why this student?
          </p>
          <ul className="mt-1.5 space-y-1">
            {why.map((bullet) => {
              const tone = intelToneClasses(bullet.tone);
              return (
                <li
                  key={bullet.key}
                  className="flex items-start gap-2 text-xs leading-snug text-foreground/90"
                >
                  <span
                    className={cn(
                      "mt-1.5 h-1.5 w-1.5 shrink-0 rounded-full",
                      tone.marker,
                    )}
                    aria-hidden
                  />
                  {bullet.text}
                </li>
              );
            })}
          </ul>
        </div>

        {/* Opportunity framing — conversion · urgency · effort */}
        <div className="mt-2.5 flex flex-wrap items-center gap-x-4 gap-y-1.5">
          {opportunities.map((op) => {
            const tone = intelToneClasses(op.tone);
            const OpIcon = op.icon;
            return (
              <span
                key={op.key}
                title={op.hint}
                className="inline-flex items-center gap-1.5 text-xs"
              >
                <OpIcon
                  className={cn("h-3.5 w-3.5 shrink-0", tone.text)}
                  aria-hidden
                />
                <span className="text-muted-foreground">{op.facet}</span>
                <span className={cn("font-semibold", tone.text)}>
                  {op.value}
                </span>
              </span>
            );
          })}
        </div>

        {/* Next best action */}
        <p className="mt-2.5 line-clamp-2 text-sm leading-snug text-muted-foreground">
          <span className="font-medium text-foreground/80">Next: </span>
          {item.nextBestAction || "Review and reach out"}
        </p>

        {/* Routing */}
        <div className="mt-2.5 flex flex-wrap items-center gap-1.5">
          <MetaChip
            icon={owner.icon}
            label={owner.label}
            tone="primary"
            prefix="Owner"
          />
          <MetaChip icon={channel.icon} label={channel.label} tone="neutral" />
        </div>
      </div>

      <ArrowUpRight
        className="h-5 w-5 shrink-0 self-start text-muted-foreground/50 transition-colors group-hover:text-primary"
        aria-hidden
      />
    </Link>
  );
}
