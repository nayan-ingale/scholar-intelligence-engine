"use client";

/**
 * BookCounsellorCTA — the advisor's bridge to the human hand-off.
 * =============================================================================
 * Renders deterministically from `recommendationStrength` (LLD §13 decision 7:
 * the model decides the strength, the FE maps it to UI):
 *   • NONE   → nothing (handled by the caller; this returns null defensively).
 *   • SOFT   → a calm inline "a counsellor could help here" suggestion line.
 *   • STRONG → a prominent, warm card with a primary "Book a counsellor" button.
 *
 * Routing to /booking is delegated via `onBook` so the panel/page owns
 * navigation (keeps this component pure + testable).
 */

import * as React from "react";
import { ArrowRight, CalendarCheck, LifeBuoy } from "lucide-react";

import { cn } from "@/lib/utils";
import type { RecommendationStrength } from "@/lib/types";
import { Button } from "@/components/ui/button";
import { FadeIn } from "@/components/motion";

export interface BookCounsellorCTAProps {
  strength: RecommendationStrength;
  onBook: () => void;
  className?: string;
}

export function BookCounsellorCTA({
  strength,
  onBook,
  className,
}: BookCounsellorCTAProps) {
  if (strength === "NONE") return null;

  if (strength === "SOFT") {
    return (
      <FadeIn className={cn("flex justify-start", className)}>
        <button
          type="button"
          onClick={onBook}
          className="group ml-10 inline-flex items-center gap-2 rounded-full border border-border bg-accent/50 px-3 py-1.5 text-xs font-medium text-accent-foreground transition-colors hover:bg-accent"
        >
          <LifeBuoy className="h-3.5 w-3.5 text-primary" />
          A counsellor could help you decide this
          <ArrowRight className="h-3.5 w-3.5 transition-transform group-hover:translate-x-0.5" />
        </button>
      </FadeIn>
    );
  }

  // STRONG
  return (
    <FadeIn className={cn("ml-10", className)}>
      <div className="overflow-hidden rounded-2xl border border-primary/30 bg-brand-wash shadow-soft">
        <div className="flex items-start gap-3 p-4">
          <span className="mt-0.5 flex h-9 w-9 shrink-0 items-center justify-center rounded-xl bg-primary/12 text-primary">
            <LifeBuoy className="h-5 w-5" />
          </span>
          <div className="flex-1">
            <p className="text-sm font-semibold text-foreground">
              This is a great moment to talk to a counsellor
            </p>
            <p className="mt-1 text-[13px] leading-relaxed text-muted-foreground">
              A Leap counsellor can give you a confident, personal answer — and
              they&rsquo;ll already be briefed on everything you&rsquo;ve
              explored and asked here.
            </p>
            <Button
              size="sm"
              className="mt-3 gap-1.5"
              onClick={onBook}
            >
              <CalendarCheck className="h-4 w-4" />
              Book a counsellor
              <ArrowRight className="h-4 w-4" />
            </Button>
          </div>
        </div>
      </div>
    </FadeIn>
  );
}
