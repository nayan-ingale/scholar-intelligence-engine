"use client";

/**
 * Shared async-state surfaces for the counsellor pages — premium, on-brand
 * loading / empty / error states so no live backend is fine during build.
 * No hardcoded demo data ever leaks into these (they render structure only).
 */

import * as React from "react";
import { AlertCircle, Inbox, RefreshCw, Sparkles } from "lucide-react";

import { cn } from "@/lib/utils";
import { Button } from "@/components/ui/button";
import {
  Card,
  CardContent,
  CardHeader,
  CardTitle,
} from "@/components/ui/card";
import { Skeleton } from "@/components/ui/skeleton";

/** A centred message card used for empty + error states. */
export function StateMessage({
  icon: Icon,
  title,
  description,
  action,
  tone = "muted",
  className,
}: {
  icon: typeof Inbox;
  title: string;
  description?: string;
  action?: React.ReactNode;
  tone?: "muted" | "danger";
  className?: string;
}) {
  return (
    <Card className={cn("border-dashed", className)}>
      <CardContent className="flex flex-col items-center justify-center gap-3 px-6 py-14 text-center">
        <span
          className={cn(
            "flex h-12 w-12 items-center justify-center rounded-xl",
            tone === "danger"
              ? "bg-destructive/10 text-destructive"
              : "bg-muted text-muted-foreground",
          )}
        >
          <Icon className="h-6 w-6" />
        </span>
        <div className="space-y-1">
          <h3 className="font-display text-base font-semibold text-foreground">
            {title}
          </h3>
          {description && (
            <p className="mx-auto max-w-md text-sm text-muted-foreground">
              {description}
            </p>
          )}
        </div>
        {action}
      </CardContent>
    </Card>
  );
}

/** Empty-state convenience wrapper. */
export function EmptyState(props: {
  title: string;
  description?: string;
  action?: React.ReactNode;
  className?: string;
}) {
  return <StateMessage icon={Inbox} tone="muted" {...props} />;
}

/** Error-state convenience wrapper with an optional retry button. */
export function ErrorState({
  title = "Something went wrong",
  description = "We couldn't load this right now. Please try again.",
  onRetry,
  className,
}: {
  title?: string;
  description?: string;
  onRetry?: () => void;
  className?: string;
}) {
  return (
    <StateMessage
      icon={AlertCircle}
      tone="danger"
      title={title}
      description={description}
      className={className}
      action={
        onRetry && (
          <Button variant="outline" size="sm" onClick={onRetry} className="gap-2">
            <RefreshCw className="h-4 w-4" />
            Retry
          </Button>
        )
      }
    />
  );
}

/** Skeleton list for the brief queue while loading. */
export function QueueSkeleton({ rows = 5 }: { rows?: number }) {
  return (
    <div className="space-y-3">
      {Array.from({ length: rows }).map((_, i) => (
        <Card key={i} className="flex items-center gap-4 p-4">
          <Skeleton className="h-6 w-6 rounded-full" />
          <Skeleton className="h-16 w-16 rounded-full" />
          <div className="flex-1 space-y-2">
            <Skeleton className="h-4 w-1/3" />
            <Skeleton className="h-3 w-2/3" />
            <div className="flex gap-2">
              <Skeleton className="h-6 w-24 rounded-full" />
              <Skeleton className="h-6 w-28 rounded-full" />
            </div>
          </div>
        </Card>
      ))}
    </div>
  );
}

/** Skeleton for the student detail two-column layout. */
export function StudentDetailSkeleton() {
  return (
    <div className="grid gap-6 lg:grid-cols-[minmax(0,1fr)_minmax(0,1.25fr)]">
      <div className="space-y-6">
        <Card className="p-6">
          <div className="flex items-center gap-4">
            <Skeleton className="h-14 w-14 rounded-full" />
            <div className="flex-1 space-y-2">
              <Skeleton className="h-5 w-1/2" />
              <Skeleton className="h-3 w-2/3" />
            </div>
          </div>
          <div className="mt-5 space-y-3">
            {Array.from({ length: 5 }).map((_, i) => (
              <Skeleton key={i} className="h-6 w-full" />
            ))}
          </div>
        </Card>
        <Card className="p-6">
          <Skeleton className="h-5 w-32" />
          <div className="mt-4 space-y-3">
            {Array.from({ length: 5 }).map((_, i) => (
              <Skeleton key={i} className="h-10 w-full" />
            ))}
          </div>
        </Card>
      </div>
      <div className="space-y-6">
        <Card className="p-6">
          <div className="flex items-center gap-5">
            <Skeleton className="h-36 w-36 rounded-full" />
            <div className="flex-1 space-y-3">
              <Skeleton className="h-6 w-24 rounded-full" />
              <Skeleton className="h-4 w-2/3" />
              <Skeleton className="h-4 w-1/2" />
            </div>
          </div>
          <div className="mt-6 space-y-3">
            {Array.from({ length: 4 }).map((_, i) => (
              <Skeleton key={i} className="h-4 w-full" />
            ))}
          </div>
        </Card>
        <Card className="p-6">
          <Skeleton className="h-5 w-40" />
          <div className="mt-4 space-y-3">
            {Array.from({ length: 6 }).map((_, i) => (
              <Skeleton key={i} className="h-4 w-full" />
            ))}
          </div>
        </Card>
      </div>
    </div>
  );
}

/* ---------------------------------------------------------------------------
 * AiBriefPreparing — the premium "Preparing AI Brief…" state.
 * The pay-off moment: while the backend computes the briefing live via Claude
 * (or the bundled brief is still loading), we show the AI visibly "doing its
 * homework" — a labelled header that matches the real AiBriefCard chrome, a
 * cycling "analysing the conversation" status line, and shimmer skeleton lines
 * shaped like the brief's sections so the reveal feels like a continuation,
 * not a layout jump. Purely presentational; no fabricated content.
 * ------------------------------------------------------------------------ */

/** Status lines that cycle so the wait reads as active analysis, not a spinner. */
const PREPARING_STEPS = [
  "Reading the conversation…",
  "Extracting goals and concerns…",
  "Reviewing what the advisor already covered…",
  "Drafting your recommended opening…",
  "Composing the brief…",
] as const;

/** A single shimmering placeholder bar (sweeps a soft highlight across itself). */
function ShimmerBar({ className }: { className?: string }) {
  return (
    <span
      className={cn(
        "relative block overflow-hidden rounded-md bg-muted",
        "after:absolute after:inset-0 after:-translate-x-full after:content-['']",
        "after:bg-gradient-to-r after:from-transparent after:via-card/70 after:to-transparent",
        "motion-safe:after:animate-[shimmer_1.6s_ease-in-out_infinite]",
        className,
      )}
      aria-hidden
    />
  );
}

export function AiBriefPreparing({ className }: { className?: string }) {
  const [step, setStep] = React.useState(0);

  React.useEffect(() => {
    const id = window.setInterval(() => {
      setStep((s) => (s + 1) % PREPARING_STEPS.length);
    }, 1400);
    return () => window.clearInterval(id);
  }, []);

  return (
    <Card
      className={cn("overflow-hidden", className)}
      role="status"
      aria-live="polite"
      aria-busy="true"
      aria-label="Preparing AI Brief"
    >
      {/* Header mirrors AiBriefCard so the reveal is a continuation, not a jump */}
      <CardHeader className="flex-row items-center justify-between gap-3 space-y-0 border-b border-border bg-primary/5 py-4">
        <div className="flex items-center gap-2">
          <span className="flex h-8 w-8 items-center justify-center rounded-lg bg-primary/12 text-primary">
            <Sparkles className="h-4 w-4 motion-safe:animate-pulse" aria-hidden />
          </span>
          <div>
            <CardTitle className="text-base">Preparing AI Brief…</CardTitle>
            <p
              key={step}
              className="animate-fade-in text-xs text-muted-foreground"
            >
              {PREPARING_STEPS[step]}
            </p>
          </div>
        </div>
        {/* Three "thinking" dots */}
        <span className="flex shrink-0 items-center gap-1" aria-hidden>
          {[0, 1, 2].map((d) => (
            <span
              key={d}
              className="h-1.5 w-1.5 rounded-full bg-primary/50 motion-safe:animate-pulse"
              style={{ animationDelay: `${d * 160}ms` }}
            />
          ))}
        </span>
      </CardHeader>

      <CardContent className="space-y-6 pt-6">
        {/* Lead summary shimmer */}
        <div className="space-y-2">
          <ShimmerBar className="h-4 w-full" />
          <ShimmerBar className="h-4 w-[92%]" />
          <ShimmerBar className="h-4 w-3/4" />
        </div>

        {/* Two side-by-side blocks (goals / concerns) */}
        <div className="grid gap-4 sm:grid-cols-2">
          {[0, 1].map((c) => (
            <div
              key={c}
              className="space-y-2.5 rounded-lg border border-border bg-background/60 p-4"
            >
              <ShimmerBar className="h-3 w-20" />
              <ShimmerBar className="h-3 w-full" />
              <ShimmerBar className="h-3 w-4/5" />
            </div>
          ))}
        </div>

        {/* Highlighted "recommended opening" block */}
        <div className="space-y-2 rounded-lg border border-primary/20 bg-primary/5 p-4">
          <ShimmerBar className="h-3 w-32" />
          <ShimmerBar className="h-4 w-full" />
          <ShimmerBar className="h-4 w-2/3" />
        </div>

        {/* Talking-point lines */}
        <div className="space-y-2.5">
          <ShimmerBar className="h-3 w-28" />
          {[0, 1, 2].map((l) => (
            <ShimmerBar key={l} className="h-3.5 w-full" />
          ))}
        </div>
      </CardContent>
    </Card>
  );
}
