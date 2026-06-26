"use client";

/**
 * LearningLoopPanel — recorded outcomes feeding back into the engine.
 * =============================================================================
 * Closes the story: each logged outcome nudges the decision weights so the
 * next readiness score and AI Brief get sharper. The panel makes that visible:
 *   • The loop explainer (flow diagram)
 *   • "AI learned" insight cards derived from each outcome
 *   • Raw outcome history with how each one shifts the model
 */

import * as React from "react";
import {
  ArrowRight,
  Brain,
  RefreshCw,
  Sparkles,
  TrendingUp,
} from "lucide-react";

import { cn } from "@/lib/utils";
import { Stagger, StaggerItem } from "@/components/motion";
import type { Outcome } from "@/lib/types";
import {
  EmptyHint,
  PanelCard,
  PanelHeading,
} from "@/components/manager/manager-shared";
import { absoluteTime, outcomeStyle, relativeTime } from "./format";

/* -------------------------------------------------------------------------- */
/* AI-learned insight derivation                                               */
/* -------------------------------------------------------------------------- */

interface AiInsight {
  text: string;
  tone: string;
}

function deriveInsight(outcome: Outcome): AiInsight | null {
  switch (outcome.type) {
    case "PAID":
      return {
        text: "Payment confirmed: profile updated to reflect strong conversion intent. Future similar profiles will be scored higher.",
        tone: "text-success",
      };
    case "BOOKED":
      return {
        text: "Booking signal logged: counsellor-contact improved this student's readiness trajectory. Pattern added to model.",
        tone: "text-info",
      };
    case "BLOCKER_CONFIRMED":
      return {
        text: outcome.note?.trim()
          ? `Blocker validated${outcome.note ? ` ("${outcome.note.slice(0, 60)}…")` : ""}. Engine re-weights this blocker type for similar profiles.`
          : "Blocker confirmed. Engine reinforces this signal for students with matching behaviour patterns.",
        tone: "text-warning",
      };
    case "BLOCKER_WRONG":
      return {
        text: "Blocker incorrect. Engine recalibrates — this signal type is down-weighted for this profile pattern going forward.",
        tone: "text-muted-foreground",
      };
    case "RESCHEDULED":
      return {
        text: "Rescheduled outcome recorded. Model learns that momentum is preserved — re-engagement timing adjusted.",
        tone: "text-info",
      };
    case "NO_RESPONSE":
      return {
        text: "No response logged. Disengagement risk flagged. Future briefs for this profile will surface earlier re-engagement nudges.",
        tone: "text-muted-foreground",
      };
    case "DROPPED":
      return {
        text: "Drop-off recorded. Profile cluster updated — similar students will be flagged earlier in the funnel.",
        tone: "text-band-risk",
      };
    default:
      return null;
  }
}

/* -------------------------------------------------------------------------- */
/* What shifts in the model                                                    */
/* -------------------------------------------------------------------------- */

function loopEffect(type: Outcome["type"]): { text: string; tone: string } {
  switch (type) {
    case "PAID":
      return { text: "Strong positive — confirms conversion intent", tone: "text-success" };
    case "BOOKED":
      return { text: "Positive — momentum toward a decision", tone: "text-info" };
    case "BLOCKER_CONFIRMED":
      return { text: "Reinforces the flagged blocker's weight", tone: "text-warning" };
    case "BLOCKER_WRONG":
      return { text: "Recalibrates — the flagged blocker was off", tone: "text-muted-foreground" };
    case "RESCHEDULED":
      return { text: "Neutral — keeps the student in play", tone: "text-info" };
    case "NO_RESPONSE":
      return { text: "Caution — engagement may be slipping", tone: "text-muted-foreground" };
    case "DROPPED":
      return { text: "Negative — lowers readiness sharply", tone: "text-band-risk" };
    default:
      return { text: "Feeds the next decision", tone: "text-muted-foreground" };
  }
}

/* -------------------------------------------------------------------------- */
/* Component                                                                   */
/* -------------------------------------------------------------------------- */

export interface LearningLoopPanelProps {
  outcomes?: Outcome[];
  className?: string;
}

export function LearningLoopPanel({ outcomes, className }: LearningLoopPanelProps) {
  const history = [...(outcomes ?? [])].sort(
    (a, b) => new Date(b.at).getTime() - new Date(a.at).getTime(),
  );

  const insights = history
    .map((o) => ({ outcome: o, insight: deriveInsight(o) }))
    .filter((x) => x.insight != null);

  return (
    <div className={cn("flex flex-col gap-6", className)}>
      {/* Loop explainer */}
      <PanelCard>
        <PanelHeading
          icon={<RefreshCw className="h-4 w-4" />}
          title="How the platform learns"
          subtitle="Every recorded outcome tunes the next decision"
        />
        <div className="flex flex-wrap items-center gap-2 p-5 text-sm sm:p-6">
          {["Counsellor acts", "Records outcome", "Engine re-weights", "Sharper next brief"].map(
            (step, i, arr) => (
              <React.Fragment key={step}>
                <span className="rounded-full bg-secondary px-3 py-1.5 text-xs font-medium text-secondary-foreground">
                  {step}
                </span>
                {i < arr.length - 1 && (
                  <ArrowRight className="h-3.5 w-3.5 text-muted-foreground/50" aria-hidden />
                )}
              </React.Fragment>
            ),
          )}
        </div>
      </PanelCard>

      {/* AI learned insights */}
      {insights.length > 0 && (
        <PanelCard>
          <PanelHeading
            icon={<Brain className="h-4 w-4" />}
            title="AI learned"
            subtitle="What the platform understood from recorded outcomes"
          />
          <Stagger className="flex flex-col gap-2 p-4 sm:p-5">
            {insights.map(({ outcome, insight }) => (
              <StaggerItem key={outcome.id}>
                <div className="flex items-start gap-3 rounded-xl border border-primary/10 bg-primary/[0.03] px-4 py-3">
                  <Sparkles className="mt-0.5 h-4 w-4 shrink-0 text-primary/60" />
                  <div className="min-w-0 flex-1">
                    <p className={cn("text-xs font-semibold", insight!.tone)}>
                      {outcomeStyle(outcome.type).label}
                    </p>
                    <p className="mt-0.5 text-xs leading-relaxed text-muted-foreground">
                      {insight!.text}
                    </p>
                  </div>
                </div>
              </StaggerItem>
            ))}
          </Stagger>
        </PanelCard>
      )}

      {/* Recorded outcomes history */}
      <PanelCard>
        <PanelHeading
          icon={<TrendingUp className="h-4 w-4" />}
          title="Recorded outcomes"
          subtitle="What's already fed back into the model"
        />
        {history.length === 0 ? (
          <EmptyHint icon={<TrendingUp className="h-6 w-6" />}>
            No outcomes recorded yet. As you log results, you&rsquo;ll see them
            shaping the next decision here.
          </EmptyHint>
        ) : (
          <Stagger className="divide-y divide-border">
            {history.map((o) => {
              const style = outcomeStyle(o.type);
              const Icon = style.icon;
              const effect = loopEffect(o.type);
              return (
                <StaggerItem key={o.id}>
                  <div className="flex items-start gap-3 px-5 py-3.5 sm:px-6">
                    <span className="mt-0.5 flex h-8 w-8 shrink-0 items-center justify-center rounded-full bg-secondary text-secondary-foreground">
                      <Icon className="h-4 w-4" aria-hidden />
                    </span>
                    <div className="min-w-0 flex-1">
                      <div className="flex items-center justify-between gap-2">
                        <span className="text-sm font-medium text-foreground">
                          {style.label}
                        </span>
                        <span
                          className="shrink-0 text-xs text-muted-foreground"
                          title={absoluteTime(o.at)}
                        >
                          {relativeTime(o.at)}
                        </span>
                      </div>
                      <p className={cn("mt-0.5 text-xs font-medium", effect.tone)}>
                        {effect.text}
                      </p>
                      {o.note?.trim() && (
                        <p className="mt-1 text-sm leading-snug text-muted-foreground">
                          {o.note}
                        </p>
                      )}
                    </div>
                  </div>
                </StaggerItem>
              );
            })}
          </Stagger>
        )}
      </PanelCard>
    </div>
  );
}
