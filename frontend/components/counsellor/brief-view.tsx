"use client";

/**
 * BriefView — the Daily Action Brief body (counsellor home, /brief).
 * =============================================================================
 * Header: "Good morning, {counsellorName}." + the headline
 *   "Yesterday {interactedYesterday} students interacted · AI flagged
 *    {flaggedCount} needing attention"
 * then a ranked queue of QueueCards (one per flagged student).
 *
 * Data: `useBrief()` (GET /brief). The flagged count is `queue.length` — the
 * BriefResponse models flagged students AS the queue (no separate count field).
 * Loading / empty / error states are all handled; no demo data is hardcoded.
 */

import * as React from "react";
import { ListChecks, Sparkles } from "lucide-react";

import { useBrief } from "@/lib/queries";
import {
  FadeIn,
  PageTransition,
  Stagger,
  StaggerItem,
  AnimatedNumber,
} from "@/components/motion";
import { QueueCard } from "./queue-card";
import { OvernightInsights } from "./overnight-insights";
import {
  EmptyState,
  ErrorState,
  QueueSkeleton,
} from "./state-view";

export function BriefView() {
  const { data, isLoading, isError, refetch, isFetching } = useBrief();

  const counsellorName = data?.counsellorName?.trim() || "there";
  const interacted = data?.interactedYesterday ?? 0;
  const queue = data?.queue ?? [];
  const flaggedCount = queue.length;

  return (
    <PageTransition className="px-4 py-8 sm:px-6 lg:py-10">
      {/* Header */}
      <FadeIn>
        <header className="space-y-2">
          <p className="flex items-center gap-1.5 text-xs font-semibold uppercase tracking-[0.16em] text-primary">
            <ListChecks className="h-3.5 w-3.5" aria-hidden />
            Counsellor · Daily Action Brief
          </p>
          <h1 className="font-display text-3xl font-semibold tracking-tight text-foreground sm:text-4xl">
            Good morning, {counsellorName}.
          </h1>
          <p className="text-[15px] leading-relaxed text-muted-foreground">
            {isLoading ? (
              "Pulling together yesterday's activity…"
            ) : (
              <>
                Yesterday{" "}
                <AnimatedNumber
                  value={interacted}
                  className="font-semibold text-foreground tabular-nums"
                />{" "}
                {interacted === 1 ? "student" : "students"} interacted ·{" "}
                <span className="inline-flex items-center gap-1 font-semibold text-foreground">
                  <Sparkles className="h-3.5 w-3.5 text-primary" aria-hidden />
                  AI flagged{" "}
                  <AnimatedNumber
                    value={flaggedCount}
                    className="tabular-nums"
                  />
                </span>{" "}
                needing attention
              </>
            )}
          </p>
        </header>
      </FadeIn>

      {/* Today's AI Insights — the overnight rollup of yesterday's behaviour */}
      {!isLoading && !isError && queue.length > 0 && (
        <div className="mt-6">
          <OvernightInsights queue={queue} interactedYesterday={interacted} />
        </div>
      )}

      {/* Queue */}
      <div className="mt-8">
        {isLoading ? (
          <QueueSkeleton rows={5} />
        ) : isError ? (
          <ErrorState
            title="Couldn't load your brief"
            description="The daily brief is unavailable right now. Try again in a moment."
            onRetry={() => refetch()}
          />
        ) : queue.length === 0 ? (
          <EmptyState
            title="You're all caught up"
            description="No students were flagged for attention today. New signals will surface here as students engage."
          />
        ) : (
          <>
            <div className="mb-3 flex items-center justify-between">
              <h2 className="font-display text-sm font-semibold uppercase tracking-wide text-muted-foreground">
                Ranked queue
              </h2>
              <span className="text-xs text-muted-foreground">
                {flaggedCount} {flaggedCount === 1 ? "student" : "students"}
                {isFetching && " · refreshing…"}
              </span>
            </div>
            <Stagger className="space-y-3">
              {queue.map((item, i) => (
                <StaggerItem key={item.studentId}>
                  <QueueCard item={item} rank={i + 1} />
                </StaggerItem>
              ))}
            </Stagger>
          </>
        )}
      </div>
    </PageTransition>
  );
}
