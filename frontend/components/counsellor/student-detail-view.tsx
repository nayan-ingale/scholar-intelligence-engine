"use client";

import * as React from "react";
import Link from "next/link";
import { ArrowLeft, BrainCircuit, Clock, LayoutDashboard, User } from "lucide-react";
import { usePathname, useRouter, useSearchParams } from "next/navigation";
import { toast } from "sonner";

import { useStudent, useAiBrief } from "@/lib/queries";
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/card";
import { Tabs, TabsContent, TabsList, TabsTrigger } from "@/components/ui/tabs";
import { FadeIn, PageTransition } from "@/components/motion";

import { ProfileSummary } from "./profile-summary";
import { AdvisorProfileCard } from "./advisor-profile-card";
import { ProfileFitCard } from "./profile-fit-card";
import { Timeline } from "./timeline";
import { DecisionCard } from "./decision-card";
import { AiBriefCard } from "./ai-brief-card";
import { OpportunitiesPanel } from "./opportunities-panel";
import { OutcomeForm } from "./outcome-form";
import { readConfidence } from "./format";
import {
  AiBriefPreparing,
  EmptyState,
  ErrorState,
  StudentDetailSkeleton,
} from "./state-view";

export interface StudentDetailViewProps {
  studentId: string;
}

const TABS = [
  { value: "brief", label: "AI Brief", icon: LayoutDashboard },
  { value: "intelligence", label: "Intelligence", icon: BrainCircuit },
  { value: "profile", label: "Profile", icon: User },
  { value: "timeline", label: "Timeline & Outcomes", icon: Clock },
] as const;

type TabValue = (typeof TABS)[number]["value"];
const VALID_TABS = new Set<string>(TABS.map((t) => t.value));

export function StudentDetailView({ studentId }: StudentDetailViewProps) {
  const router = useRouter();
  const pathname = usePathname();
  const searchParams = useSearchParams();

  const studentQuery = useStudent(studentId);
  const { data, isLoading, isError, refetch, isFetching } = studentQuery;

  const needsSeparateBrief = !isLoading && !!data && !data.aiBrief;
  const aiBriefQuery = useAiBrief(studentId, { enabled: needsSeparateBrief });
  const aiBrief = data?.aiBrief ?? aiBriefQuery.data;

  const [isRegenerating, setIsRegenerating] = React.useState(false);
  const handleRegenerate = React.useCallback(async () => {
    setIsRegenerating(true);
    try {
      await Promise.all([
        refetch(),
        needsSeparateBrief ? aiBriefQuery.refetch() : Promise.resolve(),
      ]);
      toast.success("Decision snapshot refreshed");
    } catch {
      toast.error("Couldn't refresh the decision");
    } finally {
      setIsRegenerating(false);
    }
  }, [refetch, aiBriefQuery, needsSeparateBrief]);

  const isPreparingBrief =
    !aiBrief &&
    (isRegenerating ||
      (needsSeparateBrief && (aiBriefQuery.isLoading || aiBriefQuery.isFetching)));

  // Tab state synced to ?tab= for deep links
  const urlTab = searchParams.get("tab");
  const initialTab: TabValue =
    urlTab && VALID_TABS.has(urlTab) ? (urlTab as TabValue) : "brief";
  const [tab, setTab] = React.useState<TabValue>(initialTab);

  React.useEffect(() => {
    if (urlTab && VALID_TABS.has(urlTab) && urlTab !== tab) {
      setTab(urlTab as TabValue);
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [urlTab]);

  const changeTab = React.useCallback(
    (next: string) => {
      const value = (VALID_TABS.has(next) ? next : "brief") as TabValue;
      setTab(value);
      const params = new URLSearchParams(searchParams.toString());
      params.set("tab", value);
      router.replace(`${pathname}?${params.toString()}`, { scroll: false });
    },
    [pathname, router, searchParams],
  );

  return (
    <PageTransition className="px-4 py-8 sm:px-6 lg:py-10">
      <FadeIn className="mb-6">
        <div className="flex items-center justify-between">
          <Link
            href="/workspace"
            className="inline-flex items-center gap-1.5 rounded-md text-sm font-medium text-muted-foreground transition-colors hover:text-foreground focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring focus-visible:ring-offset-2 max-sm:min-h-[44px] max-sm:py-2"
          >
            <ArrowLeft className="h-4 w-4" aria-hidden />
            Back to workspace
          </Link>
          {isFetching && !isLoading && (
            <span className="text-xs text-muted-foreground">refreshing…</span>
          )}
        </div>
      </FadeIn>

      {isLoading ? (
        <StudentDetailSkeleton />
      ) : isError || !data ? (
        <ErrorState
          title="Couldn't load this student"
          description="The student record is unavailable right now. Try again in a moment."
          onRetry={() => refetch()}
        />
      ) : (
        <FadeIn>
          {/* Student name header */}
          <div className="mb-6">
            <p className="text-xs font-semibold uppercase tracking-[0.16em] text-primary">
              Counsellor · Student Briefing
            </p>
            <h1 className="mt-1 font-display text-2xl font-semibold tracking-tight text-foreground sm:text-3xl">
              {data.profile?.name ?? "Student"}
            </h1>
            {data.decision && (
              <p className="mt-1 text-sm text-muted-foreground">
                Readiness{" "}
                <span className="font-semibold text-foreground">
                  {data.decision.readiness}
                </span>{" "}
                · {data.decision.band?.replace("_", " ")}
              </p>
            )}
          </div>

          <Tabs value={tab} onValueChange={changeTab}>
            <TabsList className="flex h-auto w-full flex-wrap justify-start gap-1 bg-muted/60 p-1 mb-6">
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

            {/* ── Tab 1: AI Brief ─────────────────────────────────── */}
            <TabsContent value="brief" className="space-y-6">
              {isPreparingBrief ? (
                <AiBriefPreparing />
              ) : aiBrief ? (
                <>
                  <AiBriefCard
                    brief={aiBrief}
                    trustLevel={data.signalsSummary?.trustLevel}
                    primaryBlocker={data.decision?.reasoning?.primaryBlocker}
                    concernCue={data.decision?.reasoning?.blockerEvidence}
                    readiness={data.decision?.readiness}
                    band={data.decision?.band}
                    reasoning={data.decision?.reasoning}
                    contributions={data.decision?.contributions}
                    reveal
                  />
                  {/* Product opportunities for THIS student — the brief already
                      carries them, so we surface them where the counsellor acts
                      (no roster "needs" list here: no queue is passed). */}
                  {(aiBrief.opportunities?.length ?? 0) > 0 && (
                    <OpportunitiesPanel opportunities={aiBrief.opportunities} />
                  )}
                </>
              ) : (
                <EmptyState
                  title="AI Brief is on its way"
                  description="The AI Brief appears once Leap Advisor has spoken with the student. It's prepared automatically when they chat with the advisor or book a session."
                />
              )}
            </TabsContent>

            {/* ── Tab 2: Intelligence ──────────────────────────────── */}
            <TabsContent value="intelligence" className="space-y-6">
              <DecisionCard
                decision={data.decision}
                onRegenerate={handleRegenerate}
                isRegenerating={isRegenerating}
              />
              <ProfileFitCard
                expectationGap={aiBrief?.expectationGap}
                alternativeUniversities={aiBrief?.alternativeUniversities}
                flexibility={aiBrief?.profile?.flexibility}
                confidence={readConfidence(aiBrief?.profile, data.signalsSummary)}
              />
            </TabsContent>

            {/* ── Tab 3: Profile ───────────────────────────────────── */}
            <TabsContent value="profile" className="space-y-6">
              <ProfileSummary
                profile={data.profile}
                currentStage={data.currentStage}
                journey={data.journey}
                signals={data.signalsSummary}
              />
              <AdvisorProfileCard profile={aiBrief?.profile} />
            </TabsContent>

            {/* ── Tab 4: Timeline & Outcomes ───────────────────────── */}
            <TabsContent value="timeline" className="space-y-6">
              <Card>
                <CardHeader className="flex-row items-center justify-between space-y-0 pb-4">
                  <CardTitle className="flex items-center gap-2 text-base">
                    <Clock className="h-4 w-4 text-muted-foreground" aria-hidden />
                    Activity timeline
                  </CardTitle>
                </CardHeader>
                <CardContent>
                  <Timeline
                    items={data.timeline}
                    scroll
                    className="h-[400px] sm:h-[480px]"
                  />
                </CardContent>
              </Card>
              <OutcomeForm
                studentId={studentId}
                previousOutcomes={data.previousOutcomes}
              />
            </TabsContent>
          </Tabs>
        </FadeIn>
      )}
    </PageTransition>
  );
}
