"use client";

/**
 * JourneyStepper — the student's path through the funnel stages.
 * =============================================================================
 * Renders `journey: string[]` (the ordered funnel) as a vertical stepper with
 * the `currentStage` highlighted. Stages before the current one read as
 * "done"; the current is active (teal); later stages are upcoming (muted).
 * Stage strings are humanised via `stageLabel`.
 */

import * as React from "react";
import { Check } from "lucide-react";

import { cn } from "@/lib/utils";
import { stageLabel } from "./format";

export interface JourneyStepperProps {
  journey: string[];
  currentStage: string;
  className?: string;
}

export function JourneyStepper({
  journey,
  currentStage,
  className,
}: JourneyStepperProps) {
  const stages = (journey ?? []).filter(Boolean);
  if (stages.length === 0) {
    return (
      <p className={cn("text-sm text-muted-foreground", className)}>
        No journey data available.
      </p>
    );
  }

  const norm = (s: string) => s.trim().toUpperCase();
  const currentIdx = stages.findIndex((s) => norm(s) === norm(currentStage));
  // If currentStage isn't found in the list, treat all as completed-up-to-end.
  const activeIdx = currentIdx === -1 ? stages.length - 1 : currentIdx;

  return (
    <ol className={cn("relative space-y-0", className)}>
      {stages.map((stage, i) => {
        const isDone = i < activeIdx;
        const isActive = i === activeIdx;
        const isLast = i === stages.length - 1;
        return (
          <li key={`${stage}-${i}`} className="relative flex gap-3 pb-4 last:pb-0">
            {/* Connector line */}
            {!isLast && (
              <span
                className={cn(
                  "absolute left-[11px] top-6 h-[calc(100%-12px)] w-0.5",
                  isDone ? "bg-primary/40" : "bg-border",
                )}
                aria-hidden
              />
            )}
            {/* Node */}
            <span
              className={cn(
                "relative z-10 flex h-6 w-6 shrink-0 items-center justify-center rounded-full border-2 transition-colors",
                isDone && "border-primary bg-primary text-primary-foreground",
                isActive && "border-primary bg-card text-primary",
                !isDone && !isActive && "border-border bg-card",
              )}
              aria-hidden
            >
              {isDone ? (
                <Check className="h-3.5 w-3.5" />
              ) : (
                <span
                  className={cn(
                    "h-2 w-2 rounded-full",
                    isActive ? "bg-primary" : "bg-border",
                  )}
                />
              )}
            </span>
            {/* Label */}
            <div className="pt-0.5">
              <p
                className={cn(
                  "text-sm leading-tight",
                  isActive
                    ? "font-semibold text-foreground"
                    : isDone
                      ? "font-medium text-foreground/70"
                      : "text-muted-foreground",
                )}
              >
                {stageLabel(stage)}
              </p>
              {isActive && (
                <span className="text-[11px] font-medium uppercase tracking-wide text-primary">
                  Current stage
                </span>
              )}
            </div>
          </li>
        );
      })}
    </ol>
  );
}
