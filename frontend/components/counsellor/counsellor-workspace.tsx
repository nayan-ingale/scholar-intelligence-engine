"use client";

/**
 * CounsellorWorkspace — the counsellor's master hub (master-detail).
 * =============================================================================
 * The workspace is the DIRECTORY + the aggregate rollups. It deliberately does
 * NOT duplicate the Daily Priority Queue (/brief) and does NOT render any single
 * student's detail inline — that lives on /students/{id}. Four tabs:
 *
 *   • Students (default) — a searchable / filterable GRID of ALL students that
 *       scales to 100. Each card scans at a glance and links to /students/{id}.
 *   • Insights           — the aggregate funnel rollup (the former Manager view,
 *       reused via <OpportunityInsights header={false}>).
 *   • Opportunities      — aggregate product opportunities + follow-up needs
 *       synthesised across the whole roster.
 *   • Learning Loop      — how recorded outcomes feed back into the engine.
 *
 * Net result: /brief (ranked worklist) ≠ /workspace (full directory + aggregate
 * rollups) ≠ /students/{id} (one student). No duplicated list.
 *
 * Data: the roster comes from useBrief() once (DecisionSummary[]); the Students
 * grid and Opportunities derive from that single list (no per-student fetches —
 * they wouldn't scale to 100). Insights owns its own useManagerOpportunities()
 * hook. The active tab syncs to `?tab=` so deep links (e.g. the retired
 * /manager → ?tab=insights redirect) land correctly.
 */

import * as React from "react";
import Link from "next/link";
import { usePathname, useRouter, useSearchParams } from "next/navigation";
import {
  BrainCircuit,
  ExternalLink,
  LayoutGrid,
  RefreshCw,
  TrendingUp,
  Users,
} from "lucide-react";

import { useQueryClient } from "@tanstack/react-query";

import { useBrief } from "@/lib/queries";
import type { Outcome, StudentDetailResponse } from "@/lib/types";
import { Tabs, TabsContent, TabsList, TabsTrigger } from "@/components/ui/tabs";
import { FadeIn, PageTransition } from "@/components/motion";
import { OpportunityInsights } from "@/components/manager";

import { StudentsGrid } from "./students-grid";
import { OpportunitiesPanel } from "./opportunities-panel";
import { LearningLoopPanel } from "./learning-loop-panel";
import { QueueSkeleton, ErrorState } from "./state-view";

/** The four workspace sections, in display order. Students leads. */
const TABS = [
  { value: "students", label: "Students", icon: Users },
  { value: "insights", label: "Insights", icon: TrendingUp },
  { value: "opportunities", label: "Opportunities", icon: BrainCircuit },
  { value: "learning", label: "Learning Loop", icon: RefreshCw },
] as const;

type TabValue = (typeof TABS)[number]["value"];

const VALID_TABS = new Set<string>(TABS.map((t) => t.value));

/**
 * Aggregate the outcomes recorded during this session — read straight from the
 * React Query cache, so the Learning Loop reflects results the moment they're
 * logged (recording an outcome invalidates that student's query) with NO extra
 * network calls. Subscribes to the cache so it updates live; the snapshot is
 * memoised by an id-signature so the reference is stable when nothing changed
 * (required by useSyncExternalStore to avoid render loops).
 */
function useRecordedOutcomes(): Outcome[] {
  const qc = useQueryClient();
  const cacheRef = React.useRef<{ sig: string; value: Outcome[] }>({
    sig: "",
    value: [],
  });

  const subscribe = React.useCallback(
    (onChange: () => void) => qc.getQueryCache().subscribe(onChange),
    [qc],
  );

  const getSnapshot = React.useCallback(() => {
    const byId = new Map<string, Outcome>();
    for (const query of qc.getQueryCache().getAll()) {
      const key = query.queryKey as unknown[];
      // Student detail queries are keyed ["student", id].
      if (key[0] !== "student" || key.length !== 2) continue;
      const data = query.state.data as StudentDetailResponse | undefined;
      for (const o of data?.previousOutcomes ?? []) {
        if (o?.id) byId.set(o.id, o);
      }
    }
    const collected = Array.from(byId.values());
    const sig = collected
      .map((o) => `${o.id}:${o.at}`)
      .sort()
      .join("|");
    if (sig !== cacheRef.current.sig) {
      cacheRef.current = { sig, value: collected };
    }
    return cacheRef.current.value;
  }, [qc]);

  return React.useSyncExternalStore(
    subscribe,
    getSnapshot,
    () => cacheRef.current.value,
  );
}

export function CounsellorWorkspace() {
  const router = useRouter();
  const pathname = usePathname();
  const searchParams = useSearchParams();

  const briefQuery = useBrief();
  const queue = React.useMemo(
    () => briefQuery.data?.queue ?? [],
    [briefQuery.data?.queue],
  );
  const counsellorName = briefQuery.data?.counsellorName?.trim() || "there";

  // Outcomes recorded this session — feeds the Learning Loop (see hook above).
  const recordedOutcomes = useRecordedOutcomes();

  // Tab state, synced to ?tab= so deep links land correctly.
  const urlTab = searchParams.get("tab");
  const initialTab: TabValue =
    urlTab && VALID_TABS.has(urlTab) ? (urlTab as TabValue) : "students";
  const [tab, setTab] = React.useState<TabValue>(initialTab);

  // Keep state in sync if the URL changes (e.g. the /manager redirect).
  React.useEffect(() => {
    if (urlTab && VALID_TABS.has(urlTab) && urlTab !== tab) {
      setTab(urlTab as TabValue);
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [urlTab]);

  const changeTab = React.useCallback(
    (next: string) => {
      const value = (VALID_TABS.has(next) ? next : "students") as TabValue;
      setTab(value);
      const params = new URLSearchParams(searchParams.toString());
      params.set("tab", value);
      router.replace(`${pathname}?${params.toString()}`, { scroll: false });
    },
    [pathname, router, searchParams],
  );

  return (
    <PageTransition className="px-4 py-8 sm:px-6 lg:py-10">
      {/* Header */}
      <FadeIn>
        <header className="flex flex-col gap-2">
          <p className="flex items-center gap-1.5 text-xs font-semibold uppercase tracking-[0.16em] text-primary">
            <LayoutGrid className="h-3.5 w-3.5" aria-hidden />
            Counsellor · Workspace
          </p>
          <div className="flex flex-wrap items-end justify-between gap-3">
            <h1 className="font-display text-3xl font-semibold tracking-tight text-foreground sm:text-4xl">
              Good morning, {counsellorName}.
            </h1>
            <Link
              href="/brief"
              className="inline-flex items-center gap-1.5 rounded-md text-sm font-medium text-muted-foreground transition-colors hover:text-foreground focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring focus-visible:ring-offset-2"
            >
              <ExternalLink className="h-4 w-4" aria-hidden />
              Open today&rsquo;s priority queue
            </Link>
          </div>
          <p className="text-[15px] leading-relaxed text-muted-foreground">
            Your directory and rollups — browse every student, then see how it
            adds up across the funnel. Working a ranked call list?{" "}
            <Link
              href="/brief"
              className="font-medium text-foreground underline-offset-4 hover:underline"
            >
              Open the daily brief
            </Link>
            .
          </p>
        </header>
      </FadeIn>

      <Tabs value={tab} onValueChange={changeTab} className="mt-6">
        <TabsList className="flex h-auto w-full flex-wrap justify-start gap-1 bg-muted/60 p-1">
          {TABS.map((t) => {
            const Icon = t.icon;
            return (
              <TabsTrigger
                key={t.value}
                value={t.value}
                className="gap-1.5 data-[state=active]:shadow-soft-sm"
              >
                <Icon className="h-3.5 w-3.5" aria-hidden />
                {t.label}
              </TabsTrigger>
            );
          })}
        </TabsList>

        {/* --- Students directory (grid of ALL students) --- */}
        <TabsContent value="students" className="mt-6">
          <StudentsSection query={briefQuery} />
        </TabsContent>

        {/* --- Insights (reused Manager opportunity rollup) --- */}
        <TabsContent value="insights" className="mt-6">
          <OpportunityInsights header={false} />
        </TabsContent>

        {/* --- Opportunities (aggregate across the roster) --- */}
        <TabsContent value="opportunities" className="mt-6">
          <OpportunitiesPanel queue={queue} />
        </TabsContent>

        {/* --- Learning Loop (how outcomes feed back) --- */}
        <TabsContent value="learning" className="mt-6">
          <LearningLoopPanel outcomes={recordedOutcomes} />
        </TabsContent>
      </Tabs>
    </PageTransition>
  );
}

/* ===========================================================================
 * Students section — owns the brief query's loading / error states, then hands
 * the roster to the grid. The grid owns search + filters + empty states.
 * ======================================================================== */

function StudentsSection({ query }: { query: ReturnType<typeof useBrief> }) {
  if (query.isLoading) return <QueueSkeleton rows={6} />;
  if (query.isError) {
    return (
      <ErrorState
        title="Couldn't load your students"
        description="The student directory is unavailable right now. Try again in a moment."
        onRetry={() => query.refetch()}
      />
    );
  }
  return (
    <StudentsGrid
      students={query.data?.queue ?? []}
      isFetching={query.isFetching}
    />
  );
}
