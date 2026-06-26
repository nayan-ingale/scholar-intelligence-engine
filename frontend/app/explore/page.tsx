"use client";

/**
 * /explore — the STUDENT hero (LLD §16/§22). Mobile-web FIRST.
 * =============================================================================
 * Assembles the entry experience around the Leap Advisor:
 *   • FilterBar          — country/budget/course/degree/intake → drives useExplore.
 *   • UniversityCard grid — view/like/shortlist/remove/compare via useExploreAction;
 *                           highlighted + rankReason rendered (badge + glow + reason).
 *   • CompareTray         — pick 2–3 → side-by-side attribute comparison.
 *   • AdvisorPanel        — the persistent Leap Advisor (one conversation).
 *
 * ── Responsive shape ──────────────────────────────────────────────────────
 *   • Mobile (<lg): single column. Listing fills the width; the advisor lives
 *     in a bottom-sheet (<AdvisorSheet>) opened by a floating "Ask Leap Advisor"
 *     button; the compare tray docks as a bottom bar.
 *   • Desktop (lg+): listing + docked advisor side-by-side.
 *
 * ── Live-influenced listing ────────────────────────────────────────────────
 * After every advisor turn the student's understanding updates server-side, so
 * `onAfterTurn` invalidates the explore query (prefix ["explore"]) → useExplore
 * refetches and the listing visibly REACTS: newly-highlighted universities glow
 * and the grid REORDERS with a framer-motion layout animation. We consume
 * `queryKeys` from lib — never edit it. The student no longer sees a surfaced
 * "what we've learned" panel; that behavioural intelligence stays server-side
 * and briefs the counsellor.
 *
 * All states (loading / empty / error) degrade gracefully; no demo data.
 */

import * as React from "react";
import { useRouter } from "next/navigation";
import { useQueryClient } from "@tanstack/react-query";
import { AnimatePresence, motion } from "framer-motion";
import { Compass, RefreshCw, SearchX, Sparkles } from "lucide-react";
import { toast } from "sonner";

import { queryKeys, useExplore, useExploreAction } from "@/lib/queries";
import type {
  ExploreActionType,
  ExploreFilters,
  ProductOpportunity,
  RecommendationStrength,
  UniversityCard as UniversityCardDTO,
} from "@/lib/types";
import { Button } from "@/components/ui/button";
import { Card } from "@/components/ui/card";
import { Skeleton } from "@/components/ui/skeleton";
import { FadeIn, PageTransition } from "@/components/motion";
import {
  AdvisorPanel,
  AdvisorSheet,
  CompareTray,
  FilterBar,
  LearnWithLeapCard,
  UniversityCard,
  type CardAction,
} from "@/components/student";

const MOTION_EASE = [0.22, 1, 0.36, 1] as const;
const COMPARE_MAX = 3;

/**
/**
 * The shared prefix of every explore query key. queryKeys.explore(filters)
 * returns ["explore", filters]; slicing to the first segment gives the prefix
 * that matches ALL filter variants on invalidation. Derived from the lib
 * registry (no magic string).
 */
const EXPLORE_KEY_PREFIX = queryKeys.explore().slice(0, 1);

export default function ExplorePage() {
  const router = useRouter();
  const queryClient = useQueryClient();

  const [filters, setFilters] = React.useState<ExploreFilters>({});

  const [advisorThinking, setAdvisorThinking] = React.useState(false);
  const [recommendation, setRecommendation] =
    React.useState<RecommendationStrength>("NONE");
  // The subtle "Learn with Leap" nudge surfaced by the advisor (optional).
  const [opportunity, setOpportunity] =
    React.useState<ProductOpportunity | null>(null);

  const explore = useExplore(filters);
  const exploreAction = useExploreAction({
    onError: (err) =>
      toast.error("Couldn't save that", { description: err.message }),
  });

  // Stable references so downstream memos/effects don't re-run every render
  // (the query returns a fresh object each time; `?? []` would re-alloc).
  const universities = React.useMemo(
    () => explore.data?.universities ?? [],
    [explore.data?.universities],
  );
  const compareTray = React.useMemo(
    () => explore.data?.compareTray ?? [],
    [explore.data?.compareTray],
  );

  /** Record a behaviour action; the hook invalidates ["explore"] on success. */
  const record = React.useCallback(
    (type: ExploreActionType, payload: Record<string, unknown>) =>
      exploreAction.mutate({ type, payload }),
    [exploreAction],
  );

  /** Card action handler — maps each card action to an ExploreActionRequest. */
  const handleCardAction = React.useCallback(
    (action: CardAction, card: UniversityCardDTO) => {
      const payload = {
        universityId: card.university.id,
        courseId: card.course?.id,
      };
      switch (action) {
        case "SHORTLIST":
          record("SHORTLIST", payload);
          toast.success(`Shortlisted ${card.university.name}`);
          break;
        case "REMOVE":
          record("REMOVE", payload);
          break;
        case "COMPARE":
          // Toggle in/out of the compare tray (cap enforced by the card UI).
          record("COMPARE", { ...payload, inTray: !card.inCompareTray });
          break;
      }
    },
    [record],
  );

  /** When filters change, refetch (via key change) + record a FILTER signal. */
  const handleFilterChange = React.useCallback(
    (next: ExploreFilters) => {
      setFilters(next);
      record("FILTER", { filters: next });
    },
    [record],
  );

  /**
   * The live-listing reaction: after an advisor turn, refetch the listing so
   * the AI's updated understanding reshapes it (re-highlight + reorder). We
   * invalidate by the ["explore"] prefix so the CURRENTLY-filtered listing
   * refetches regardless of active filters.
   */
  const handleAfterTurn = React.useCallback(() => {
    queryClient.invalidateQueries({ queryKey: EXPLORE_KEY_PREFIX });
  }, [queryClient]);

  const compareDisabled = compareTray.length >= COMPARE_MAX;

  const removeFromCompare = React.useCallback(
    (card: UniversityCardDTO) =>
      record("COMPARE", {
        universityId: card.university.id,
        courseId: card.course?.id,
        inTray: false,
      }),
    [record],
  );

  // A single AdvisorPanel instance is reused across breakpoints via this render
  // helper, so conversation/signals state never forks between desktop + sheet.
  const advisorPanel = (
    <AdvisorPanel
      onAfterTurn={handleAfterTurn}
      onOpportunity={setOpportunity}
      onThinkingChange={setAdvisorThinking}
      onRecommendationChange={setRecommendation}
      onBook={() => router.push("/booking")}
      className="h-full"
    />
  );

  const listingState = explore.isLoading
    ? "loading"
    : explore.isError
      ? "error"
      : universities.length === 0
        ? "empty"
        : "ready";

  return (
    <PageTransition className="px-4 py-6 sm:px-6 lg:py-8">
      {/* Header */}
      <FadeIn className="mb-5 flex items-start gap-3">
        <span className="flex h-11 w-11 shrink-0 items-center justify-center rounded-xl bg-primary/10 text-primary">
          <Compass className="h-6 w-6" />
        </span>
        <div>
          <h1 className="font-display text-xl font-semibold tracking-tight text-foreground sm:text-2xl">
            Explore universities
          </h1>
          <p className="mt-1 max-w-2xl text-sm text-muted-foreground">
            Filter, like, shortlist and compare — and ask the Leap Advisor
            anything. The more you chat, the sharper your list gets.
          </p>
        </div>
      </FadeIn>

      {/*
        The listing owns the full page width on every breakpoint — the advisor
        never docks. It opens only on demand from the bottom-right launcher
        (<AdvisorSheet>), so the grid can breathe (up to 3 cards per row on lg+).
      */}
      <div className="min-w-0 space-y-5 pb-24">
        <FilterBar filters={filters} onChange={handleFilterChange} />

        {/* Subtle, product-appropriate "Learn with Leap" nudge (optional) */}
        <LearnWithLeapCard opportunity={opportunity} />

        <ListingArea
          state={listingState}
          universities={universities}
          onCardAction={handleCardAction}
          compareDisabled={compareDisabled}
          isFetching={explore.isFetching}
          onRetry={() => explore.refetch()}
        />

        <CompareTray
          items={compareTray}
          max={COMPARE_MAX}
          onRemove={removeFromCompare}
          onClear={() => compareTray.forEach(removeFromCompare)}
        />
      </div>

      {/* The Leap Advisor — opens on demand from the bottom-right launcher on
          all breakpoints; idle-nudges the student if they sit untouched. */}
      <AdvisorSheet
        advisor={advisorPanel}
        compareCount={compareTray.length}
        isUpdating={advisorThinking}
        hasSuggestion={recommendation !== "NONE"}
      />
    </PageTransition>
  );
}

/* ---------------------------------------------------------------------------
 * Listing area — owns the grid + its loading/empty/error presentation.
 * ------------------------------------------------------------------------ */

function ListingArea({
  state,
  universities,
  onCardAction,
  compareDisabled,
  isFetching,
  onRetry,
}: {
  state: "loading" | "error" | "empty" | "ready";
  universities: UniversityCardDTO[];
  onCardAction: (action: CardAction, card: UniversityCardDTO) => void;
  compareDisabled: boolean;
  isFetching: boolean;
  onRetry: () => void;
}) {
  if (state === "loading") return <GridSkeleton />;

  if (state === "error") {
    return (
      <EmptyState
        icon={<RefreshCw className="h-6 w-6" />}
        title="Couldn't load universities"
        body="We couldn't reach the catalog just now. Check your connection and try again."
        action={
          <Button variant="outline" size="sm" className="gap-1.5" onClick={onRetry}>
            <RefreshCw className="h-4 w-4" />
            Retry
          </Button>
        }
      />
    );
  }

  if (state === "empty") {
    return (
      <EmptyState
        icon={<SearchX className="h-6 w-6" />}
        title="No matches for these filters"
        body="Try widening your country, budget or course filters — or ask the Leap Advisor for suggestions."
      />
    );
  }

  return (
    <div className="relative">
      {/* "Updating recommendations…" cue during a background refetch. */}
      <AnimatePresence>
        {isFetching && (
          <motion.div
            initial={{ opacity: 0, y: -6 }}
            animate={{ opacity: 1, y: 0 }}
            exit={{ opacity: 0, y: -6 }}
            className="absolute -top-1 right-0 z-10 inline-flex items-center gap-1.5 rounded-full bg-primary/10 px-2.5 py-1 text-[11px] font-medium text-primary"
          >
            <Sparkles className="h-3.5 w-3.5 animate-pulse" />
            Updating recommendations…
          </motion.div>
        )}
      </AnimatePresence>

      <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-3">
        <AnimatePresence mode="popLayout">
          {universities.map((card) => (
            <motion.div
              key={card.id}
              layout
              initial={{ opacity: 0, scale: 0.96 }}
              animate={{ opacity: 1, scale: 1 }}
              exit={{ opacity: 0, scale: 0.96 }}
              transition={{ duration: 0.4, ease: MOTION_EASE }}
            >
              <UniversityCard
                card={card}
                onAction={onCardAction}
                compareDisabled={compareDisabled}
              />
            </motion.div>
          ))}
        </AnimatePresence>
      </div>
    </div>
  );
}

function GridSkeleton() {
  return (
    <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-3">
      {Array.from({ length: 6 }).map((_, i) => (
        <Card key={i} className="p-5">
          <Skeleton className="h-5 w-20 rounded-full" />
          <Skeleton className="mt-3 h-5 w-3/4" />
          <Skeleton className="mt-2 h-4 w-1/2" />
          <div className="mt-4 flex gap-3">
            <Skeleton className="h-4 w-24" />
            <Skeleton className="h-4 w-16" />
          </div>
          <Skeleton className="mt-3 h-5 w-28" />
          <div className="mt-5 flex gap-2 border-t border-border pt-4">
            <Skeleton className="h-8 w-14 rounded-md" />
            <Skeleton className="h-8 w-8 rounded-md" />
            <Skeleton className="ml-auto h-8 w-24 rounded-md" />
          </div>
        </Card>
      ))}
    </div>
  );
}

function EmptyState({
  icon,
  title,
  body,
  action,
}: {
  icon: React.ReactNode;
  title: string;
  body: string;
  action?: React.ReactNode;
}) {
  return (
    <Card className="flex flex-col items-center gap-3 px-6 py-16 text-center">
      <span className="flex h-12 w-12 items-center justify-center rounded-xl bg-muted text-muted-foreground">
        {icon}
      </span>
      <p className="font-display text-base font-semibold tracking-tight text-foreground">
        {title}
      </p>
      <p className="max-w-sm text-sm leading-relaxed text-muted-foreground">
        {body}
      </p>
      {action}
    </Card>
  );
}
