"use client";

/**
 * Small shared layout primitives for the counsellor detail surfaces — kept
 * here so DecisionCard and AiBriefCard share one visual grammar (skimmable
 * eyebrow headers + tidy bullet lists). Presentation only.
 */

import * as React from "react";
import type { LucideIcon } from "lucide-react";

import { cn } from "@/lib/utils";

/** An eyebrow-style section header: small icon + uppercase label. */
export function SectionLabel({
  icon: Icon,
  children,
  className,
}: {
  icon?: LucideIcon;
  children: React.ReactNode;
  className?: string;
}) {
  return (
    <p
      className={cn(
        "flex items-center gap-1.5 text-xs font-semibold uppercase tracking-[0.12em] text-muted-foreground",
        className,
      )}
    >
      {Icon && <Icon className="h-3.5 w-3.5 shrink-0" aria-hidden />}
      {children}
    </p>
  );
}

/** A bullet list where each item leads with a small token-coloured marker. */
export function MarkerList({
  items,
  markerClass = "bg-primary/60",
  className,
  itemClassName,
  empty,
}: {
  items: string[];
  /** Tailwind bg-* class for the leading dot. */
  markerClass?: string;
  className?: string;
  itemClassName?: string;
  /** Rendered when there are no items. */
  empty?: React.ReactNode;
}) {
  const clean = (items ?? []).filter(Boolean);
  if (clean.length === 0) {
    return empty ? (
      <p className="text-sm text-muted-foreground">{empty}</p>
    ) : null;
  }
  return (
    <ul className={cn("space-y-1.5", className)}>
      {clean.map((item, i) => (
        <li
          key={`${item.slice(0, 24)}-${i}`}
          className={cn("flex gap-2.5 text-sm leading-snug", itemClassName)}
        >
          <span
            className={cn(
              "mt-1.5 h-1.5 w-1.5 shrink-0 rounded-full",
              markerClass,
            )}
            aria-hidden
          />
          <span className="text-foreground/90">{item}</span>
        </li>
      ))}
    </ul>
  );
}
