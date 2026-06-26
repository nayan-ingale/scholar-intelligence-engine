"use client";

/**
 * LearnWithLeapCard — the subtle, product-appropriate recommendation.
 * =============================================================================
 * When the advisor surfaces a `recommendedOpportunity` (a Leap product / next
 * step — e.g. an IELTS prep track, a loan eligibility check), we show it as a
 * quiet, tasteful "Learn with Leap" card in the student's experience. It is a
 * helpful nudge, NEVER pushy: calm copy, a single soft CTA, dismissible feel.
 *
 * It animates in gently when the opportunity arrives and animates out if it
 * clears. Pure presentation — the page passes the opportunity in.
 */

import * as React from "react";
import { AnimatePresence, motion } from "framer-motion";
import { ArrowUpRight, Sparkles } from "lucide-react";

import { cn } from "@/lib/utils";
import type { ProductOpportunity } from "@/lib/types";

const MOTION_EASE = [0.22, 1, 0.36, 1] as const;

export interface LearnWithLeapCardProps {
  opportunity?: ProductOpportunity | null;
  className?: string;
}

export function LearnWithLeapCard({
  opportunity,
  className,
}: LearnWithLeapCardProps) {
  const valid = opportunity && opportunity.title?.trim();
  const href = opportunity?.productUrl?.trim();

  return (
    <AnimatePresence mode="wait">
      {valid ? (
        <motion.div
          key={opportunity.title}
          initial={{ opacity: 0, y: 8 }}
          animate={{ opacity: 1, y: 0 }}
          exit={{ opacity: 0, y: -8 }}
          transition={{ duration: 0.4, ease: MOTION_EASE }}
          className={className}
        >
          <Body opportunity={opportunity} href={href} />
        </motion.div>
      ) : null}
    </AnimatePresence>
  );
}

function Body({
  opportunity,
  href,
}: {
  opportunity: ProductOpportunity;
  href?: string;
}) {
  const inner = (
    <>
      <span className="mt-0.5 flex h-9 w-9 shrink-0 items-center justify-center rounded-xl bg-primary/12 text-primary">
        <Sparkles className="h-[18px] w-[18px]" />
      </span>
      <div className="min-w-0 flex-1">
        <p className="text-[11px] font-semibold uppercase tracking-[0.14em] text-primary/80">
          Learn with Leap
        </p>
        <p className="mt-1 text-sm font-semibold text-foreground">
          {opportunity.title}
        </p>
        {opportunity.reason?.trim() && (
          <p className="mt-1 text-[13px] leading-relaxed text-muted-foreground">
            {opportunity.reason}
          </p>
        )}
        {href && (
          <span className="mt-2 inline-flex items-center gap-1 text-xs font-medium text-primary">
            Explore this
            <ArrowUpRight className="h-3.5 w-3.5 transition-transform group-hover:translate-x-0.5 group-hover:-translate-y-0.5" />
          </span>
        )}
      </div>
    </>
  );

  const shell =
    "group flex items-start gap-3 rounded-2xl border border-primary/20 bg-brand-wash p-4 shadow-soft-sm transition-colors";

  // Real product URLs are external; keep them safe with rel + a new tab.
  if (href) {
    const external = /^https?:\/\//i.test(href);
    return (
      <a
        href={href}
        {...(external
          ? { target: "_blank", rel: "noopener noreferrer" }
          : {})}
        className={cn(shell, "hover:border-primary/40")}
      >
        {inner}
      </a>
    );
  }

  return <div className={shell}>{inner}</div>;
}
