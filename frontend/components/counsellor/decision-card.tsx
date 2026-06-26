"use client";

/**
 * DecisionCard — the Decision Intelligence panel for one student.
 * =============================================================================
 * The counsellor's "what to do and why" surface, built entirely from the
 * engine's `DecisionResponse` (LLD §12):
 *   • A prominent ReadinessGauge + band
 *   • Primary blocker + evidence
 *   • Recommended owner + recommended channel
 *   • Talking points · Next best action · WhatsApp draft
 *   • Claude's reasoning + a confidence read-out
 *   • A "Regenerate" affordance (re-pulls the live decision snapshot)
 *
 * The score is always the engine's; Claude's `reasoning` is presented as the
 * narrative layer. Regeneration is delegated to the caller (the page wires it
 * to the query's refetch, since lib exposes no recompute hook).
 */

import * as React from "react";
import {
  Activity,
  Compass,
  Lightbulb,
  ListChecks,
  RefreshCw,
  Sparkles,
  Target,
} from "lucide-react";

import { cn } from "@/lib/utils";
import {
  Card,
  CardContent,
  CardHeader,
  CardTitle,
} from "@/components/ui/card";
import { Button } from "@/components/ui/button";
import { Separator } from "@/components/ui/separator";
import { FadeIn } from "@/components/motion";
import type { DecisionResponse } from "@/lib/types";

import { ReadinessGauge } from "./readiness-gauge";
import { MetaChip } from "./meta-chip";
import { WhatsAppDraft } from "./whatsapp-draft";
import { RankingTransparency } from "./contribution-breakdown";
import { SectionLabel, MarkerList } from "./section";
import {
  absoluteTime,
  bandStyle,
  blockerStyle,
  channelStyle,
  confidenceLabel,
  ownerStyle,
} from "./format";

export interface DecisionCardProps {
  decision: DecisionResponse;
  /** Invoked by the Regenerate affordance (page wires to refetch/recompute). */
  onRegenerate?: () => void;
  isRegenerating?: boolean;
  className?: string;
}

export function DecisionCard({
  decision,
  onRegenerate,
  isRegenerating,
  className,
}: DecisionCardProps) {
  const band = bandStyle(decision.band);
  const reasoning = decision.reasoning;
  const blocker = blockerStyle(reasoning.primaryBlocker);
  const owner = ownerStyle(reasoning.recommendedOwner);
  const channel = channelStyle(reasoning.recommendedChannel);
  const BlockerIcon = blocker.icon;
  const confidence = Math.max(0, Math.min(100, Math.round(reasoning.confidence)));

  return (
    <Card className={cn("overflow-hidden", className)}>
      <CardHeader className="flex-row items-center justify-between gap-3 space-y-0 border-b border-border bg-muted/30 py-4">
        <div className="flex items-center gap-2">
          <span className="flex h-8 w-8 items-center justify-center rounded-lg bg-primary/10 text-primary">
            <Activity className="h-4 w-4" />
          </span>
          <div>
            <CardTitle className="text-base">Decision Intelligence</CardTitle>
            <p className="text-xs text-muted-foreground">
              Engine-computed readiness · Claude reasoning
            </p>
          </div>
        </div>
        {onRegenerate && (
          <Button
            type="button"
            variant="outline"
            size="sm"
            onClick={onRegenerate}
            disabled={isRegenerating}
            className="h-8 gap-1.5 text-xs max-sm:h-11 max-sm:px-4"
          >
            <RefreshCw
              className={cn("h-3.5 w-3.5", isRegenerating && "animate-spin")}
            />
            {isRegenerating ? "Recomputing" : "Regenerate"}
          </Button>
        )}
      </CardHeader>

      <CardContent className="space-y-6 pt-6">
        {/* Hero: gauge + band + at-a-glance routing */}
        <div className="flex flex-col items-center gap-5 sm:flex-row sm:items-center">
          <ReadinessGauge value={decision.readiness} band={decision.band} size="lg" />
          <div className="flex-1 space-y-3 text-center sm:text-left">
            <div className="flex flex-wrap items-center justify-center gap-2 sm:justify-start">
              <span
                className={cn(
                  "inline-flex items-center gap-1.5 rounded-full px-3 py-1 text-sm font-semibold",
                  band.chip,
                )}
              >
                <band.icon className="h-4 w-4" aria-hidden />
                {band.label}
              </span>
              <span className="text-sm text-muted-foreground">
                Readiness {Math.round(decision.readiness)}/100
              </span>
            </div>
            <div className="flex flex-wrap items-center justify-center gap-1.5 sm:justify-start">
              <MetaChip
                icon={owner.icon}
                label={owner.label}
                tone="primary"
                prefix="Owner"
              />
              <MetaChip
                icon={channel.icon}
                label={channel.label}
                tone="info"
                prefix="Channel"
              />
            </div>
            {decision.computedAt && (
              <p className="text-xs text-muted-foreground">
                Snapshot computed {absoluteTime(decision.computedAt)}
              </p>
            )}
          </div>
        </div>

        {/* Explainability — the "Why this recommendation?" block: Claude's
            narrative reasoning PLUS the required, signed contribution
            breakdown that produced the 0–100 readiness. The system shows
            its work — this is what beats a black box. */}
        <FadeIn>
          <section className="space-y-4 rounded-lg border border-primary/15 bg-background/60 p-4">
            <SectionLabel icon={Sparkles} className="text-primary/80">
              Why this recommendation?
            </SectionLabel>

            {reasoning.reasoning && (
              <p className="text-sm leading-relaxed text-foreground/90">
                {reasoning.reasoning}
              </p>
            )}

            {/* Ranking transparency — the literal, signed engine signals that
                lifted or lowered this student's priority. No black box. */}
            <RankingTransparency contributions={decision.contributions} />
          </section>
        </FadeIn>

        <Separator />

        {/* Primary blocker + evidence */}
        <section className="space-y-2">
          <SectionLabel icon={Target}>Primary blocker</SectionLabel>
          <div className="flex flex-wrap items-center gap-2">
            <span
              className={cn(
                "inline-flex items-center gap-1.5 rounded-full px-3 py-1 text-sm font-semibold",
                blocker.positive
                  ? "bg-success/12 text-success"
                  : "bg-warning/12 text-warning",
              )}
            >
              <BlockerIcon className="h-4 w-4" aria-hidden />
              {blocker.label}
            </span>
            <span className="text-xs text-muted-foreground">{blocker.hint}</span>
          </div>
          {reasoning.blockerEvidence && (
            <p className="text-sm leading-relaxed text-foreground/90">
              {reasoning.blockerEvidence}
            </p>
          )}
        </section>

        {/* Next best action */}
        {reasoning.nextBestAction && (
          <section className="rounded-lg border border-primary/20 bg-primary/5 p-4">
            <SectionLabel icon={Lightbulb} className="mb-1.5 text-primary/80">
              Next best action
            </SectionLabel>
            <p className="text-sm font-medium leading-relaxed text-foreground">
              {reasoning.nextBestAction}
            </p>
            {reasoning.expectedMilestone && (
              <p className="mt-1.5 flex items-center gap-1.5 text-xs text-muted-foreground">
                <Target className="h-3.5 w-3.5" aria-hidden />
                Target milestone: {reasoning.expectedMilestone}
              </p>
            )}
          </section>
        )}

        {/* Talking points */}
        {reasoning.talkingPoints?.length > 0 && (
          <section className="space-y-2">
            <SectionLabel icon={ListChecks}>Talking points</SectionLabel>
            <MarkerList items={reasoning.talkingPoints} />
          </section>
        )}

        {/* WhatsApp draft */}
        {reasoning.whatsappDraft && (
          <WhatsAppDraft draft={reasoning.whatsappDraft} />
        )}

        {/* Confidence read-out for Claude's reasoning */}
        <ConfidenceMeter value={confidence} />
      </CardContent>
    </Card>
  );
}

/** A slim confidence read-out (0–100) for Claude's reasoning. */
function ConfidenceMeter({ value }: { value: number }) {
  const tone =
    value >= 80
      ? "bg-success"
      : value >= 55
        ? "bg-info"
        : "bg-warning";
  return (
    <div className="flex items-center gap-3 border-t border-border pt-4">
      <Compass className="h-4 w-4 shrink-0 text-muted-foreground" aria-hidden />
      <div className="flex-1">
        <div className="flex items-center justify-between text-xs">
          <span className="font-medium text-foreground/80">
            {confidenceLabel(value)}
          </span>
          <span className="font-mono tabular-nums text-muted-foreground">
            {value}%
          </span>
        </div>
        <div className="mt-1.5 h-1.5 overflow-hidden rounded-full bg-muted">
          <div
            className={cn("h-full rounded-full transition-all duration-700", tone)}
            style={{ width: `${value}%` }}
          />
        </div>
      </div>
    </div>
  );
}
