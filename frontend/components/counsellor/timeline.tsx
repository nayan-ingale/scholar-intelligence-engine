"use client";

/**
 * Timeline — the student's activity, newest first.
 * =============================================================================
 * Renders the backend's computed union (`StudentDetailResponse.timeline`),
 * which already fuses typed funnel signals + AI-advisor chat turns + booking +
 * outcomes (LLD §10 StudentService: "timeline = computed union"). Each item is
 * iconised + toned by its `type` via `timelineStyle`, with a relative time.
 *
 * Items are re-sorted newest-first defensively (the API is time-ordered, but we
 * don't assume a direction). An optional `extraItems` lets a caller merge in
 * additional client-known events without the component owning any fetching.
 */

import * as React from "react";

import { cn } from "@/lib/utils";
import { ScrollArea } from "@/components/ui/scroll-area";
import type { TimelineItem } from "@/lib/types";
import { relativeTime, absoluteTime, timelineStyle } from "./format";

export interface TimelineProps {
  items: TimelineItem[];
  /** Optional extra events to merge into the union before sorting. */
  extraItems?: TimelineItem[];
  /** Cap the rendered rows (rest are still scrollable if scroll=true). */
  max?: number;
  /** Wrap in a fixed-height ScrollArea (good for dense detail columns). */
  scroll?: boolean;
  className?: string;
}

export function Timeline({
  items,
  extraItems,
  max,
  scroll = false,
  className,
}: TimelineProps) {
  const merged = React.useMemo(() => {
    const all = [...(items ?? []), ...(extraItems ?? [])].filter(Boolean);
    const sorted = all.sort((a, b) => {
      const ta = new Date(a.at).getTime();
      const tb = new Date(b.at).getTime();
      if (Number.isNaN(ta) || Number.isNaN(tb)) return 0;
      return tb - ta; // newest first
    });
    return typeof max === "number" ? sorted.slice(0, max) : sorted;
  }, [items, extraItems, max]);

  if (merged.length === 0) {
    return (
      <p className={cn("text-sm text-muted-foreground", className)}>
        No activity recorded yet.
      </p>
    );
  }

  const list = (
    <ol className="relative space-y-0">
      {merged.map((item, i) => {
        const style = timelineStyle(item.type);
        const Icon = style.icon;
        const isLast = i === merged.length - 1;
        return (
          <li
            key={`${item.type}-${item.at}-${i}`}
            className="relative flex gap-3 pb-4 last:pb-0"
          >
            {!isLast && (
              <span
                className="absolute left-[15px] top-8 h-[calc(100%-16px)] w-px bg-border"
                aria-hidden
              />
            )}
            <span
              className={cn(
                "relative z-10 flex h-8 w-8 shrink-0 items-center justify-center rounded-full border border-border bg-card",
                style.accent,
              )}
              aria-hidden
            >
              <Icon className="h-4 w-4" />
            </span>
            <div className="min-w-0 flex-1 pt-1">
              <p className="text-sm leading-snug text-foreground/90">
                {item.label}
              </p>
              <p
                className="text-xs text-muted-foreground"
                title={absoluteTime(item.at)}
              >
                {relativeTime(item.at)}
              </p>
            </div>
          </li>
        );
      })}
    </ol>
  );

  if (scroll) {
    return (
      <ScrollArea className={cn("h-[420px] pr-3", className)}>{list}</ScrollArea>
    );
  }
  return <div className={className}>{list}</div>;
}
