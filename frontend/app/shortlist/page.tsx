"use client";

/**
 * /shortlist — the student's saved universities, as cards.
 * =============================================================================
 * Reached from the bookmark icon in the top nav (STUDENT only). It reuses the
 * Explore listing's `UniversityCard` so a shortlisted school looks identical to
 * how it appeared in the grid — just collected in one place. Actions route
 * through the same `useExploreAction` mutation as Explore (REMOVE un-shortlists;
 * COMPARE toggles the tray), so state stays single-sourced and invalidation
 * keeps both pages in sync.
 *
 * The shortlist comes straight off the explore DTO's `shortlist` slice (already
 * computed server-side) — no new endpoint. All states (loading / empty / error)
 * degrade gracefully.
 */

import * as React from "react";
import { useRouter } from "next/navigation";
import { AnimatePresence, motion } from "framer-motion";
import { ArrowLeft, Bookmark, Compass, RefreshCw } from "lucide-react";
import { toast } from "sonner";

import { useExplore, useExploreAction } from "@/lib/queries";
import type {
  ExploreActionType,
  UniversityCard as UniversityCardDTO,
} from "@/lib/types";
import { Button } from "@/components/ui/button";
import { Card } from "@/components/ui/card";
import { Skeleton } from "@/components/ui/skeleton";
import { FadeIn, PageTransition } from "@/components/motion";
import { UniversityCard, type CardAction } from "@/components/student";

const MOTION_EASE = [0.22, 1, 0.36, 1] as const;

export default function ShortlistPage() {
  const router = useRouter();

  const explore = useExplore({});
  const exploreAction = useExploreAction({
    onError: (err) =>
      toast.error("Couldn't save that", { description: err.message }),
  });

  const shortlist = React.useMemo(
    () => explore.data?.shortlist ?? [],
    [explore.data?.shortlist],
  );
  const compareTray = explore.data?.compareTray ?? [];
  const compareDisabled = compareTray.length >= 3;

  // The mutation hook already invalidates ["explore"] on success, so both this
  // page and Explore refetch — no extra invalidation needed here.
  const record = React.useCallback(
    (type: ExploreActionType, payload: Record<string, unknown>) =>
      exploreAction.mutate({ type, payload }),
    [exploreAction],
  );

  const handleCardAction = React.useCallback(
    (action: CardAction, card: UniversityCardDTO) => {
      const payload = {
        universityId: card.university.id,
        courseId: card.course?.id,
      };
      switch (action) {
        case "REMOVE":
          record("REMOVE", payload);
          toast.success(`Removed ${card.university.name}`);
          break;
        case "SHORTLIST":
          record("SHORTLIST", payload);
          break;
        case "COMPARE":
          record("COMPARE", { ...payload, inTray: !card.inCompareTray });
          break;
      }
    },
    [record],
  );

  const state = explore.isLoading
    ? "loading"
    : explore.isError
      ? "error"
      : shortlist.length === 0
        ? "empty"
        : "ready";

  return (
    <PageTransition className="px-4 py-6 sm:px-6 lg:py-8">
      {/* Header */}
      <FadeIn className="mb-5 flex items-start gap-3">
        <span className="flex h-11 w-11 shrink-0 items-center justify-center rounded-xl bg-primary/10 text-primary">
          <Bookmark className="h-6 w-6" />
        </span>
        <div className="min-w-0 flex-1">
          <h1 className="font-display text-xl font-semibold tracking-tight text-foreground sm:text-2xl">
            Your shortlist
            {shortlist.length > 0 && (
              <span className="ml-2 text-base font-medium text-muted-foreground">
                ({shortlist.length})
              </span>
            )}
          </h1>
          <p className="mt-1 max-w-2xl text-sm text-muted-foreground">
            The universities you&apos;ve saved while exploring. Remove any that
            no longer fit, or keep comparing.
          </p>
        </div>
        <Button
          variant="outline"
          size="sm"
          className="hidden shrink-0 gap-1.5 sm:inline-flex"
          onClick={() => router.push("/explore")}
        >
          <ArrowLeft className="h-4 w-4" />
          Back to explore
        </Button>
      </FadeIn>

      {state === "loading" && <GridSkeleton />}

      {state === "error" && (
        <EmptyState
          icon={<RefreshCw className="h-6 w-6" />}
          title="Couldn't load your shortlist"
          body="We couldn't reach the catalog just now. Check your connection and try again."
          action={
            <Button
              variant="outline"
              size="sm"
              className="gap-1.5"
              onClick={() => explore.refetch()}
            >
              <RefreshCw className="h-4 w-4" />
              Retry
            </Button>
          }
        />
      )}

      {state === "empty" && (
        <EmptyState
          icon={<Bookmark className="h-6 w-6" />}
          title="No shortlisted universities yet"
          body="Shortlist universities while exploring and they'll collect here for a side-by-side look."
          action={
            <Button
              size="sm"
              className="gap-1.5"
              onClick={() => router.push("/explore")}
            >
              <Compass className="h-4 w-4" />
              Explore universities
            </Button>
          }
        />
      )}

      {state === "ready" && (
        <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-3">
          <AnimatePresence mode="popLayout">
            {shortlist.map((card) => (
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
                  onAction={handleCardAction}
                  compareDisabled={compareDisabled}
                />
              </motion.div>
            ))}
          </AnimatePresence>
        </div>
      )}
    </PageTransition>
  );
}

function GridSkeleton() {
  return (
    <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-3">
      {Array.from({ length: 3 }).map((_, i) => (
        <Card key={i} className="p-5">
          <Skeleton className="h-5 w-20 rounded-full" />
          <Skeleton className="mt-3 h-5 w-3/4" />
          <Skeleton className="mt-2 h-4 w-1/2" />
          <div className="mt-4 flex gap-3">
            <Skeleton className="h-4 w-24" />
            <Skeleton className="h-4 w-16" />
          </div>
          <div className="mt-5 flex gap-2 border-t border-border pt-4">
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
