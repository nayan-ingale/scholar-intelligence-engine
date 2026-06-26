"use client";

/**
 * OpportunityInsights — the opportunity-first executive view.
 * =============================================================================
 * The closing screen of the loop: one student interaction → intelligence across
 * the whole org. Leads with OPPORTUNITY (expected conversion, intent, revenue),
 * then the supporting distributions (financial concern, counsellor load, drop-
 * off). Calm, premium, founder-language — never vanity analytics.
 *
 * This body was the standalone Manager dashboard; the Manager persona is now
 * merged into the Counsellor Workspace, so `OpportunityInsights` is reused
 * inside the Workspace "Insights" tab. It still owns its single data
 * dependency (`useManagerOpportunities()`) and the three non-happy states
 * (loading / error / empty) so each panel can assume it has data. No demo data
 * is hardcoded — empty states degrade gracefully.
 *
 * `ManagerDashboard` remains as a thin wrapper (header + body) for any direct
 * use; the Workspace tab renders `OpportunityInsights` with `header={false}`.
 */

import * as React from "react";
import { AlertTriangle, RefreshCw, TrendingUp } from "lucide-react";

import { useManagerOpportunities } from "@/lib/queries";
import { Button } from "@/components/ui/button";
import { Skeleton } from "@/components/ui/skeleton";
import { FadeIn, PageTransition } from "@/components/motion";
import { ExpectedConversion } from "./expected-conversion";
import { HighestIntentStudents } from "./highest-intent-students";
import { HighestRevenueOpportunity } from "./highest-revenue-opportunity";
import { ConcernDistribution } from "./concern-distribution";
import { CounsellorLoad } from "./counsellor-load";
import { DropoffReasons } from "./dropoff-reasons";

const PADDING = "mx-auto max-w-6xl px-4 py-8 sm:px-6 lg:py-12";

/**
 * The opportunity insights body. Set `header={false}` to embed it inside the
 * Workspace Insights tab (the tab provides its own framing); the default `true`
 * renders the standalone executive header.
 */
export function OpportunityInsights({ header = true }: { header?: boolean }) {
  const { data, isLoading, isError, error, refetch, isFetching } =
    useManagerOpportunities();

  return (
    <div>
      {header && <Header />}

      {isLoading ? (
        <DashboardSkeleton header={header} />
      ) : isError ? (
        <ErrorState
          message={
            error instanceof Error
              ? error.message
              : "We couldn't load the opportunity view."
          }
          onRetry={() => void refetch()}
          retrying={isFetching}
        />
      ) : (
        <Body data={data} topMargin={header} />
      )}
    </div>
  );
}

/**
 * Standalone wrapper (page-level transition + max-width). Kept for any direct
 * use of the dashboard outside the Workspace tab.
 */
export function ManagerDashboard() {
  return (
    <PageTransition className={PADDING}>
      <OpportunityInsights header />
    </PageTransition>
  );
}

/* --- Header ------------------------------------------------------------- */

function Header() {
  return (
    <FadeIn>
      <div className="flex items-start gap-4">
        <span className="flex h-12 w-12 shrink-0 items-center justify-center rounded-xl bg-primary/10 text-primary">
          <TrendingUp className="h-6 w-6" />
        </span>
        <div className="flex-1">
          <p className="text-xs font-semibold uppercase tracking-[0.16em] text-muted-foreground">
            Manager · Opportunity-first
          </p>
          <h1 className="mt-2 text-3xl font-semibold tracking-tight text-foreground">
            Opportunity View
          </h1>
          <p className="mt-2 max-w-2xl text-[15px] leading-relaxed text-muted-foreground">
            Where the revenue and intent are, right now. One student interaction
            lights up the whole org — turned into the next best action, not a
            wall of vanity metrics.
          </p>
        </div>
      </div>
    </FadeIn>
  );
}

/* --- Happy path --------------------------------------------------------- */

function Body({
  data,
  topMargin,
}: {
  data: ReturnType<typeof useManagerOpportunities>["data"];
  topMargin: boolean;
}) {
  // `data` is defined here (not loading / not error), but stay defensive about
  // individual fields since the backend is still being built in parallel.
  return (
    <div
      className={
        topMargin
          ? "mt-8 flex flex-col gap-6 lg:mt-10 lg:gap-8"
          : "flex flex-col gap-6 lg:gap-8"
      }
    >
      {/* Hero: the opportunity in 10 seconds — same CAC, more revenue. */}
      <FadeIn>
        <ExpectedConversion data={data?.expectedConversion} />
      </FadeIn>

      {/* The two opportunity card lists — intent + revenue, side by side. */}
      <FadeIn delay={0.06}>
        <div className="grid items-start gap-6 lg:grid-cols-2">
          <HighestIntentStudents students={data?.highestIntent ?? []} />
          <HighestRevenueOpportunity
            items={data?.highestRevenueOpportunity ?? []}
          />
        </div>
      </FadeIn>

      {/* Supporting context — clean bars/lists, not a wall of charts. */}
      <FadeIn delay={0.12}>
        <div className="grid items-start gap-6 lg:grid-cols-2">
          <ConcernDistribution
            items={data?.financialConcernDistribution ?? []}
          />
          <DropoffReasons items={data?.dropoffReasons ?? []} />
        </div>
      </FadeIn>

      <FadeIn delay={0.18}>
        <CounsellorLoad items={data?.counsellorLoad ?? []} />
      </FadeIn>
    </div>
  );
}

/* --- Loading ------------------------------------------------------------ */

function DashboardSkeleton({ header }: { header: boolean }) {
  return (
    <div
      className={
        header
          ? "mt-8 flex flex-col gap-6 lg:mt-10 lg:gap-8"
          : "flex flex-col gap-6 lg:gap-8"
      }
      aria-busy
      aria-live="polite"
    >
      {/* Hero stat row */}
      <div className="rounded-lg border border-primary/20 bg-brand-wash p-6 sm:p-8">
        <Skeleton className="h-7 w-56 rounded-md" />
        <Skeleton className="mt-3 h-6 w-72 rounded-md" />
        <div className="mt-6 grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-3">
          <Skeleton className="h-28 w-full rounded-lg" />
          <Skeleton className="h-28 w-full rounded-lg" />
          <Skeleton className="h-28 w-full rounded-lg" />
        </div>
      </div>
      <div className="grid gap-6 lg:grid-cols-2">
        <Skeleton className="h-80 w-full rounded-lg" />
        <Skeleton className="h-80 w-full rounded-lg" />
      </div>
      <div className="grid gap-6 lg:grid-cols-2">
        <Skeleton className="h-72 w-full rounded-lg" />
        <Skeleton className="h-72 w-full rounded-lg" />
      </div>
      <Skeleton className="h-64 w-full rounded-lg" />
    </div>
  );
}

/* --- Error -------------------------------------------------------------- */

function ErrorState({
  message,
  onRetry,
  retrying,
}: {
  message: string;
  onRetry: () => void;
  retrying: boolean;
}) {
  return (
    <FadeIn className="mt-8">
      <div className="flex flex-col items-center justify-center gap-4 rounded-lg border border-dashed border-border bg-card px-6 py-16 text-center">
        <span className="flex h-12 w-12 items-center justify-center rounded-full bg-destructive/10 text-destructive">
          <AlertTriangle className="h-6 w-6" />
        </span>
        <div className="max-w-sm">
          <h2 className="text-lg font-semibold text-foreground">
            Couldn&apos;t load the opportunity view
          </h2>
          <p className="mt-1 text-sm text-muted-foreground">{message}</p>
        </div>
        <Button
          variant="outline"
          onClick={onRetry}
          disabled={retrying}
          className="gap-2"
        >
          <RefreshCw className={retrying ? "animate-spin" : undefined} />
          {retrying ? "Retrying…" : "Try again"}
        </Button>
      </div>
    </FadeIn>
  );
}
