"use client";

/**
 * Manager — shared primitives & formatters.
 * =============================================================================
 * The single source of palette + formatting + the executive card shell for the
 * Manager opportunity view. Wave-4 refocus: this surface LEADS with calm,
 * premium opportunity cards and uses clean CSS bar/segment treatments instead
 * of chart libraries — so every panel reads on-palette (teal + warm neutrals),
 * speaks founder language (revenue · intent · conversion), and stays off the
 * recharts rainbow.
 *
 * Exposed:
 *   • formatMoney / formatCompactMoney / formatPercent — number → founder copy
 *   • bandLabel / bandBadgeVariant — ReadinessBand → label / Badge variant
 *   • blockerLabel / ownerLabel — enum → human label
 *   • initials — name → avatar fallback
 *   • PanelCard / PanelHeading — the consistent panel shell every section uses
 *   • MeterBar — a single clean proportional bar (track + fill, no chart)
 *   • EmptyHint — the calm "nothing here yet" inline state for a panel
 */

import * as React from "react";

import { cn } from "@/lib/utils";
import type { BadgeProps } from "@/components/ui/badge";
import type { BlockerType, Owner, ReadinessBand } from "@/lib/types";

/* ===========================================================================
 * Formatters — money / percent / enum labels.
 * ======================================================================== */

/**
 * Full revenue figure with the ₹ sign and Indian-style grouping. The contract
 * is "currency-agnostic number"; the product is Leap (INR), so we present ₹ and
 * group with the en-IN locale. No decimals — these are headline figures.
 */
export function formatMoney(value: number): string {
  if (!Number.isFinite(value)) return "—";
  return `₹${Math.round(value).toLocaleString("en-IN")}`;
}

/**
 * Compact revenue for tight stat cards / labels (₹12.4L, ₹3.2Cr) using the
 * Indian numbering system (lakh / crore).
 */
export function formatCompactMoney(value: number): string {
  if (!Number.isFinite(value)) return "—";
  const abs = Math.abs(value);
  if (abs >= 1e7) return `₹${trim(value / 1e7)}Cr`;
  if (abs >= 1e5) return `₹${trim(value / 1e5)}L`;
  if (abs >= 1e3) return `₹${trim(value / 1e3)}K`;
  return `₹${Math.round(value)}`;
}

/**
 * Revenue already denominated in LAKHS — the manager contract sends e.g.
 * expectedRevenue = 14.68 meaning ₹14.68 lakh. Renders with the Indian unit so a
 * small figure reads correctly ("₹14.7L", "₹2.5Cr") — never a bare, confusing "₹15".
 */
export function formatLakhs(lakhs: number): string {
  if (!Number.isFinite(lakhs)) return "—";
  const abs = Math.abs(lakhs);
  if (abs >= 100) return `₹${trim(lakhs / 100)}Cr`;
  return `₹${trim(lakhs)}L`;
}

function trim(n: number): string {
  // One decimal, but drop a trailing ".0" so "₹12L" not "₹12.0L".
  return n.toFixed(1).replace(/\.0$/, "");
}

export function formatPercent(value: number, fractionDigits = 0): string {
  if (!Number.isFinite(value)) return "—";
  return `${value.toFixed(fractionDigits)}%`;
}

/* --- Enum → human copy -------------------------------------------------- */

const BAND_LABEL: Record<ReadinessBand, string> = {
  HOT: "Hot",
  WARM: "Warm",
  COOL: "Cool",
  AT_RISK: "At risk",
};

export function bandLabel(band: ReadinessBand): string {
  return BAND_LABEL[band] ?? band;
}

/** Map a readiness band to a semantic Badge variant from the design system. */
export function bandBadgeVariant(band: ReadinessBand): BadgeProps["variant"] {
  switch (band) {
    case "HOT":
      return "success";
    case "WARM":
      return "warning";
    case "AT_RISK":
      return "destructive";
    case "COOL":
    default:
      return "info";
  }
}

const BLOCKER_LABEL: Record<BlockerType, string> = {
  FINANCIAL: "Financial",
  FAMILY: "Family",
  COURSE_FIT: "Course fit",
  DOCUMENTS: "Documents",
  DISENGAGEMENT: "Disengagement",
  COUNTRY: "Country",
  NONE: "No blocker",
};

export function blockerLabel(blocker: BlockerType): string {
  return BLOCKER_LABEL[blocker] ?? blocker;
}

const OWNER_LABEL: Record<Owner, string> = {
  COUNSELLOR: "Counsellor",
  FINANCE_COUNSELLOR: "Finance counsellor",
  AI_AGENT: "AI Agent",
};

export function ownerLabel(owner: Owner): string {
  return OWNER_LABEL[owner] ?? owner;
}

/** Initials for an avatar fallback, e.g. "Aanya Mehta" → "AM". */
export function initials(name: string): string {
  return name
    .trim()
    .split(/\s+/)
    .slice(0, 2)
    .map((part) => part.charAt(0).toUpperCase())
    .join("");
}

/* ===========================================================================
 * Panel shell — every section sits in one of these for a consistent rhythm.
 * ======================================================================== */

export function PanelCard({
  className,
  children,
  ...props
}: React.HTMLAttributes<HTMLDivElement>) {
  return (
    <section
      className={cn(
        "flex h-full flex-col rounded-lg border bg-card text-card-foreground shadow-soft-sm",
        className,
      )}
      {...props}
    >
      {children}
    </section>
  );
}

export interface PanelHeadingProps {
  /** lucide icon element, e.g. <Flame className="h-4 w-4" />. */
  icon: React.ReactNode;
  title: string;
  /** One-line founder-framing subtitle. */
  subtitle?: string;
  /** Optional right-aligned slot (e.g. a count badge). */
  aside?: React.ReactNode;
  className?: string;
}

export function PanelHeading({
  icon,
  title,
  subtitle,
  aside,
  className,
}: PanelHeadingProps) {
  return (
    <div
      className={cn(
        "flex items-start justify-between gap-3 border-b border-border px-5 py-4 sm:px-6 sm:py-5",
        className,
      )}
    >
      <div className="flex items-start gap-3">
        <span className="mt-0.5 flex h-9 w-9 shrink-0 items-center justify-center rounded-lg bg-primary/10 text-primary">
          {icon}
        </span>
        <div>
          <h2 className="text-base font-semibold leading-tight tracking-tight text-foreground">
            {title}
          </h2>
          {subtitle ? (
            <p className="mt-0.5 text-[13px] leading-snug text-muted-foreground">
              {subtitle}
            </p>
          ) : null}
        </div>
      </div>
      {aside ? <div className="shrink-0">{aside}</div> : null}
    </div>
  );
}

/* ===========================================================================
 * MeterBar — one clean proportional bar (a warm track + a token-coloured
 * fill). The single primitive the distribution / load / drop-off panels share
 * instead of a chart library. `pct` is 0–100; we floor the visible width so a
 * tiny non-zero value still reads.
 * ======================================================================== */

export function MeterBar({
  pct,
  fillClassName = "bg-primary",
  minVisible = 2,
  className,
}: {
  pct: number;
  /** Tailwind background utility for the fill (token-backed, never hex). */
  fillClassName?: string;
  /** Floor for the rendered width so small slices stay visible (%). */
  minVisible?: number;
  className?: string;
}) {
  const clamped = Number.isFinite(pct) ? Math.min(100, Math.max(0, pct)) : 0;
  const width = clamped > 0 ? Math.max(clamped, minVisible) : 0;
  return (
    <span
      aria-hidden
      className={cn(
        "block h-2 w-full overflow-hidden rounded-full bg-secondary",
        className,
      )}
    >
      <span
        className={cn(
          "block h-full rounded-full transition-[width] duration-700 ease-out",
          fillClassName,
        )}
        style={{ width: `${width}%` }}
      />
    </span>
  );
}

/* ===========================================================================
 * Empty hint — calm inline placeholder when a panel has no data.
 * ======================================================================== */

export function EmptyHint({
  icon,
  children,
  className,
}: {
  icon?: React.ReactNode;
  children: React.ReactNode;
  className?: string;
}) {
  return (
    <div
      className={cn(
        "flex flex-1 flex-col items-center justify-center gap-2 px-5 py-10 text-center",
        className,
      )}
    >
      {icon ? <span className="text-muted-foreground/60">{icon}</span> : null}
      <p className="max-w-[24ch] text-sm text-muted-foreground">{children}</p>
    </div>
  );
}
