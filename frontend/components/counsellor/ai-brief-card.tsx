"use client";

/**
 * AiBriefCard — titled exactly "AI Brief".
 * =============================================================================
 * The student→counsellor hand-off pay-off (LLD §13 prepareMeeting): everything
 * a counsellor needs to understand a student in UNDER TWO MINUTES, in one fixed,
 * skimmable order so it reads the same every time:
 *
 *   1. Student Snapshot     ← aiBrief.studentSnapshot (the 5-second read)
 *   2. Student Summary      ← aiBrief.conversationSummary
 *   3. Trust Level          ← signalsSummary.trustLevel  (0–100 meter)
 *   4. Primary Concern      ← decision.reasoning.primaryBlocker (+ one-line cue)
 *   5. Conversation Summary ← aiBrief.behaviourSummary (fallback conversation)
 *   6. Recommended Opening  ← aiBrief.recommendedOpening (highlighted)
 *   7. Talking Points       ← aiBrief.talkingPoints
 *   8. Next Best Action     ← aiBrief.nextBestAction
 *   9. Why this recommendation? ← decision reasoning + signed contribution breakdown
 *
 * Goals / main concerns / questions-already-asked / things-not-to-repeat are
 * surfaced alongside where they fit. The Profile Summary, Profile Fit and
 * Alternative Universities live as their own sibling cards (the detail view /
 * Workspace composes them around this brief) so each stays focused. Trust /
 * Primary Concern / the "why" inputs come from the surrounding context, passed
 * as optional props so the card stays self-contained and degrades gracefully
 * when absent. Empty fields self-hide so the brief never shows hollow sections.
 *
 * When `reveal` is true the sections cascade in (used right after the
 * "Preparing AI Brief…" state resolves) for the "the AI just finished" feel.
 */

import * as React from "react";
import {
  CircleHelp,
  Compass,
  Gauge,
  Lightbulb,
  MessageSquareQuote,
  ShieldAlert,
  ShieldCheck,
  Sparkles,
  Target,
  TriangleAlert,
} from "lucide-react";

import { cn } from "@/lib/utils";
import {
  Card,
  CardContent,
  CardHeader,
  CardTitle,
} from "@/components/ui/card";
import { Badge } from "@/components/ui/badge";
import { Stagger, StaggerItem } from "@/components/motion";
import type {
  AiBrief,
  BlockerType,
  DecisionReasoning,
  ReadinessBand,
  SignalContribution,
} from "@/lib/types";

import { SectionLabel, MarkerList } from "./section";
import { RankingTransparency } from "./contribution-breakdown";
import { absoluteTime } from "./format";
import { interpretReadiness, toneClasses } from "./interpret";

export interface AiBriefCardProps {
  brief: AiBrief;
  /** Conversation trust signal (0–100) from signalsSummary.trustLevel. */
  trustLevel?: number;
  /** The decision's primary blocker — rendered as the headline "Primary concern". */
  primaryBlocker?: BlockerType;
  /** One-line evidence cue for the primary concern (decision.reasoning.blockerEvidence). */
  concernCue?: string;
  /**
   * Engine-computed readiness (0–100) + its band — rendered as a plain-language
   * explainer ("78 · Warm — close to ready…") so the score means something.
   */
  readiness?: number;
  band?: ReadinessBand;
  /** Claude's narrative reasoning for the "Why this recommendation?" close. */
  reasoning?: DecisionReasoning;
  /** Signed per-signal contributions — the explainable score breakdown. */
  contributions?: SignalContribution[];
  /** Cascade the sections in on mount (the "just generated" reveal). */
  reveal?: boolean;
  className?: string;
}

export function AiBriefCard({
  brief,
  trustLevel,
  readiness,
  band,
  reasoning,
  contributions,
  reveal = true,
  className,
}: AiBriefCardProps) {
  const goals = (brief.studentGoals ?? []).filter(Boolean);
  const concerns = (brief.mainConcerns ?? []).filter(Boolean);
  const questions = (brief.questionsAlreadyAsked ?? []).filter(Boolean);
  const notToRepeat = (brief.thingsNotToRepeat ?? []).filter(Boolean);

  // §4 Conversation Summary leads on behaviourSummary; per the spec it falls
  // back to conversationSummary when behaviour is empty. Since §1 already shows
  // conversationSummary, we only surface §4 when behaviour adds something new —
  // otherwise the fallback text is already on screen and we hide §4.
  const summary = brief.conversationSummary?.trim() ?? "";
  const behaviour = brief.behaviourSummary?.trim() ?? "";
  const conversationSummary = behaviour && behaviour !== summary ? behaviour : "";

  const hasTrust = typeof trustLevel === "number";
  const hasReadiness = typeof readiness === "number" && !!band;

  // §9 "Why this recommendation?" — Claude's narrative + the signed engine
  // signals behind the rank. Self-hides when neither input is present.
  const reasoningText = reasoning?.reasoning?.trim();
  const hasContributions = !!contributions && contributions.length > 0;
  const hasWhy = !!reasoningText || hasContributions;

  return (
    <Card className={cn("overflow-hidden", className)}>
      <CardHeader className="flex-row items-center justify-between gap-3 space-y-0 border-b border-border bg-primary/5 py-4">
        <div className="flex min-w-0 items-center gap-2">
          <span className="flex h-8 w-8 shrink-0 items-center justify-center rounded-lg bg-primary/12 text-primary">
            <Sparkles className="h-4 w-4" />
          </span>
          <div className="min-w-0">
            <CardTitle className="text-base">AI Brief</CardTitle>
            <p className="text-xs text-muted-foreground">
              Understand this student in under two minutes
            </p>
          </div>
        </div>
        <Badge
          variant="success"
          className="shrink-0 gap-1 rounded-full text-[10px]"
        >
          <Sparkles className="h-3 w-3" />
          Prepared
        </Badge>
      </CardHeader>

      <CardContent className="pt-6">
        <Stagger
          // Re-key on the brief so a fresh/regenerated brief re-runs the reveal
          // cascade; a stable key when reveal is off keeps it static.
          key={reveal ? brief.preparedAt ?? "brief" : "static"}
          className="space-y-6"
        >
          {/* 1 · Student Snapshot — the 5-second "who is this" read */}
          {brief.studentSnapshot?.trim() && (
            <StaggerItem>
              <section className="rounded-lg border border-primary/15 bg-primary/[0.04] p-4">
                <SectionLabel icon={Sparkles} className="mb-1.5 text-primary/80">
                  Student snapshot
                </SectionLabel>
                <p className="text-[15px] font-semibold leading-relaxed text-foreground">
                  {brief.studentSnapshot}
                </p>
              </section>
            </StaggerItem>
          )}

          {/* 2 · Student Summary — the 10-second read */}
          {brief.conversationSummary && (
            <StaggerItem>
              <section className="space-y-1.5">
                <SectionLabel icon={Sparkles}>Student summary</SectionLabel>
                <p className="text-[15px] font-medium leading-relaxed text-foreground">
                  {brief.conversationSummary}
                </p>
              </section>
            </StaggerItem>
          )}

          {/* Readiness explainer — what the score MEANS + what to do now */}
          {hasReadiness && (
            <StaggerItem>
              <ReadinessExplainer
                readiness={readiness as number}
                band={band as ReadinessBand}
              />
            </StaggerItem>
          )}

          {/* Trust Level — the at-a-glance relationship read */}
          {hasTrust && (
            <StaggerItem>
              <TrustMeter value={trustLevel as number} />
            </StaggerItem>
          )}

          {/* Goals + main concerns — the core of the situation */}
          {(goals.length > 0 || concerns.length > 0) && (
            <StaggerItem>
              <div className="grid gap-4 sm:grid-cols-2">
                {goals.length > 0 && (
                  <div className="rounded-lg border border-border bg-background/60 p-4">
                    <SectionLabel icon={Target} className="mb-2.5">
                      Goals
                    </SectionLabel>
                    <MarkerList items={goals} markerClass="bg-primary/60" />
                  </div>
                )}
                {concerns.length > 0 && (
                  <div className="rounded-lg border border-warning/25 bg-warning/[0.06] p-4">
                    <SectionLabel
                      icon={TriangleAlert}
                      className="mb-2.5 text-warning/80"
                    >
                      Main concerns
                    </SectionLabel>
                    <ul className="flex flex-wrap gap-1.5">
                      {concerns.map((c, i) => (
                        <li key={`${c.slice(0, 20)}-${i}`}>
                          <span className="inline-flex rounded-md bg-warning/12 px-2 py-1 text-xs font-medium text-warning">
                            {c}
                          </span>
                        </li>
                      ))}
                    </ul>
                  </div>
                )}
              </div>
            </StaggerItem>
          )}

          {/* 4 · Conversation Summary (behaviour read) */}
          {conversationSummary && (
            <StaggerItem>
              <section className="space-y-1.5">
                <SectionLabel icon={Compass}>Conversation summary</SectionLabel>
                <p className="text-sm leading-relaxed text-muted-foreground">
                  {conversationSummary}
                </p>
              </section>
            </StaggerItem>
          )}

          {/* 5 · Recommended Opening — the highlighted "say this first" */}
          {brief.recommendedOpening && (
            <StaggerItem>
              <section className="rounded-lg border border-primary/20 bg-primary/5 p-4">
                <SectionLabel
                  icon={MessageSquareQuote}
                  className="mb-1.5 text-primary/80"
                >
                  Recommended opening
                </SectionLabel>
                <p className="text-sm font-medium italic leading-relaxed text-foreground">
                  &ldquo;{brief.recommendedOpening}&rdquo;
                </p>
              </section>
            </StaggerItem>
          )}

          {/* Questions already asked + things not to repeat */}
          {(questions.length > 0 || notToRepeat.length > 0) && (
            <StaggerItem>
              <div className="grid gap-4 sm:grid-cols-2">
                {questions.length > 0 && (
                  <section className="space-y-2">
                    <SectionLabel icon={CircleHelp}>
                      Already asked the AI
                    </SectionLabel>
                    <MarkerList items={questions} markerClass="bg-info/60" />
                  </section>
                )}
                {notToRepeat.length > 0 && (
                  <section className="space-y-2">
                    <SectionLabel
                      icon={ShieldAlert}
                      className="text-band-risk/80"
                    >
                      Don&rsquo;t repeat
                    </SectionLabel>
                    <MarkerList
                      items={notToRepeat}
                      markerClass="bg-band-risk/60"
                    />
                  </section>
                )}
              </div>
            </StaggerItem>
          )}

          {/* 9 · Why this recommendation? — reasoning + signed ranking signals */}
          {hasWhy && (
            <StaggerItem>
              <section className="space-y-3 rounded-lg border border-primary/15 bg-primary/[0.03] p-4">
                <SectionLabel icon={Sparkles} className="text-primary/80">
                  Why this recommendation?
                </SectionLabel>
                {reasoningText && (
                  <p className="text-sm leading-relaxed text-foreground/90">
                    {reasoningText}
                  </p>
                )}
                {hasContributions && (
                  <RankingTransparency contributions={contributions} />
                )}
              </section>
            </StaggerItem>
          )}

          {brief.preparedAt && (
            <StaggerItem>
              <p className="text-right text-xs text-muted-foreground">
                Prepared {absoluteTime(brief.preparedAt)}
              </p>
            </StaggerItem>
          )}
        </Stagger>
      </CardContent>
    </Card>
  );
}

/* ---------------------------------------------------------------------------
 * Readiness explainer — turns the engine's 0–100 score + band into plain
 * language: what the band MEANS for this student and what to do now. The number
 * never stands alone. Colour is token-driven via the interpret tone map.
 * ------------------------------------------------------------------------ */
function ReadinessExplainer({
  readiness,
  band,
}: {
  readiness: number;
  band: ReadinessBand;
}) {
  const read = interpretReadiness(readiness, band);
  const tone = toneClasses(read.tone);
  return (
    <section className={cn("rounded-lg border p-4", tone.border, tone.surface)}>
      <div className="flex items-center gap-2">
        <Gauge className={cn("h-4 w-4 shrink-0", tone.text)} aria-hidden />
        <SectionLabel className={tone.text}>Readiness</SectionLabel>
      </div>
      <p className="mt-2 text-sm font-semibold leading-snug text-foreground">
        {read.headline}
      </p>
      <p className="mt-1 text-xs leading-relaxed text-muted-foreground">
        {read.meaning}
      </p>
      <p className="mt-2 flex items-start gap-1.5 text-sm font-medium leading-snug text-foreground">
        <Lightbulb
          className={cn("mt-0.5 h-3.5 w-3.5 shrink-0", tone.text)}
          aria-hidden
        />
        {read.action}
      </p>
    </section>
  );
}

/* ---------------------------------------------------------------------------
 * Trust Level — a small 0–100 meter + qualitative badge. Trust reads warm
 * (success) when high, neutral in the middle, cautionary (risk) when low.
 * ------------------------------------------------------------------------ */
function TrustMeter({ value }: { value: number }) {
  const v = Math.max(0, Math.min(100, Math.round(value)));
  const tone =
    v >= 67
      ? { bar: "bg-success", text: "text-success", label: "High" }
      : v >= 34
        ? { bar: "bg-info", text: "text-info", label: "Building" }
        : { bar: "bg-band-risk", text: "text-band-risk", label: "Low" };
  return (
    <div className="rounded-lg border border-border bg-background/60 p-4">
      <div className="flex items-center justify-between">
        <SectionLabel icon={ShieldCheck}>Trust level</SectionLabel>
        <span
          className={cn(
            "rounded-full px-2 py-0.5 text-[11px] font-semibold tabular-nums",
            tone.text,
          )}
        >
          {tone.label} · {v}
        </span>
      </div>
      <div
        className="mt-2.5 h-1.5 overflow-hidden rounded-full bg-muted"
        role="meter"
        aria-valuemin={0}
        aria-valuemax={100}
        aria-valuenow={v}
        aria-valuetext={`Trust level ${v} of 100, ${tone.label}`}
      >
        <div
          className={cn(
            "h-full rounded-full transition-[width] duration-700 ease-out",
            tone.bar,
          )}
          style={{ width: `${v}%` }}
        />
      </div>
    </div>
  );
}

