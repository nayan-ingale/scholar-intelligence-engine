"use client";

/**
 * HandoffConfirmation — the emotional pivot of the demo.
 * =============================================================================
 * After useBook() resolves, the booking returns `{appointment, decision,
 * aiBrief}` (LLD §3.2). This screen celebrates the hand-off: the counsellor is
 * already being briefed by AI. It reads ONLY from the BookingResponse — a
 * confident confirmation, a glimpse of what the AI has prepared for the
 * counsellor, and the readiness the engine computed.
 *
 * Premium, calm, and reassuring — no raw JSON, no debug surfaces.
 */

import * as React from "react";
import {
  ArrowRight,
  CalendarCheck,
  CheckCircle2,
  FileText,
  Sparkles,
  Target,
} from "lucide-react";

import { cn } from "@/lib/utils";
import type { BookingResponse } from "@/lib/types";
import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import { Card } from "@/components/ui/card";
import { AnimatedNumber, FadeIn, Stagger, StaggerItem } from "@/components/motion";

const BAND_LABEL: Record<string, string> = {
  HOT: "High intent",
  WARM: "Engaged",
  COOL: "Exploring",
  AT_RISK: "Needs attention",
};

function bandVariant(band?: string): "success" | "warning" | "info" | "secondary" {
  switch (band) {
    case "HOT":
      return "success";
    case "WARM":
      return "warning";
    case "COOL":
      return "info";
    default:
      return "secondary";
  }
}

export interface HandoffConfirmationProps {
  booking: BookingResponse;
  /** Continue exploring while waiting for the call. */
  onBackToExplore: () => void;
  className?: string;
}

export function HandoffConfirmation({
  booking,
  onBackToExplore,
  className,
}: HandoffConfirmationProps) {
  const { appointment, decision, aiBrief } = booking;

  const slotLabel = React.useMemo(() => {
    if (!appointment?.slot) return null;
    const d = new Date(appointment.slot);
    if (Number.isNaN(d.getTime())) return null;
    return d.toLocaleString("en-US", {
      weekday: "long",
      month: "long",
      day: "numeric",
      hour: "numeric",
      minute: "2-digit",
    });
  }, [appointment?.slot]);

  const concerns = (aiBrief?.mainConcerns ?? []).slice(0, 3);

  return (
    <div className={cn("mx-auto max-w-2xl", className)}>
      {/* Confirmation hero */}
      <FadeIn className="text-center">
        <span className="mx-auto flex h-14 w-14 items-center justify-center rounded-2xl bg-success/12 text-success">
          <CheckCircle2 className="h-7 w-7" />
        </span>
        <h1 className="mt-4 font-display text-2xl font-semibold tracking-tight text-foreground">
          You&rsquo;re booked
        </h1>
        {slotLabel && (
          <p className="mt-1.5 inline-flex items-center gap-1.5 text-sm text-muted-foreground">
            <CalendarCheck className="h-4 w-4" />
            {slotLabel}
          </p>
        )}
      </FadeIn>

      {/* The hero line: AI is briefing the counsellor */}
      <FadeIn delay={0.1} className="mt-6">
        <Card className="overflow-hidden border-primary/30 bg-brand-wash p-6">
          <div className="flex items-start gap-3">
            <span className="flex h-10 w-10 shrink-0 items-center justify-center rounded-xl bg-primary/12 text-primary">
              <Sparkles className="h-5 w-5" />
            </span>
            <div>
              <p className="font-display text-base font-semibold tracking-tight text-foreground">
                Your counsellor is being briefed by AI…
              </p>
              <p className="mt-1.5 text-sm leading-relaxed text-muted-foreground">
                Everything you explored and asked here has been turned into a
                preparation brief. Your counsellor will walk in already
                understanding your goals — so you can pick up right where you
                left off.
              </p>
            </div>
          </div>
        </Card>
      </FadeIn>

      {/* A glimpse of what the AI prepared */}
      {aiBrief && (
        <FadeIn delay={0.18} className="mt-4">
          <Card className="p-6">
            <div className="flex items-center gap-2">
              <FileText className="h-4 w-4 text-primary" />
              <h2 className="font-display text-sm font-semibold tracking-tight text-foreground">
                What your counsellor already knows
              </h2>
            </div>

            {(aiBrief.studentSnapshot?.trim() ||
              aiBrief.conversationSummary) && (
              <p className="mt-3 rounded-xl border border-border bg-muted/30 p-3.5 text-sm leading-relaxed text-foreground">
                {aiBrief.studentSnapshot?.trim() || aiBrief.conversationSummary}
              </p>
            )}

            <Stagger className="mt-4 space-y-4">
              {concerns.length > 0 && (
                <StaggerItem>
                  <p className="mb-1.5 text-xs font-medium uppercase tracking-wide text-muted-foreground">
                    Top things to address
                  </p>
                  <div className="flex flex-wrap gap-1.5">
                    {concerns.map((concern) => (
                      <Badge key={concern} variant="secondary" className="font-normal">
                        {concern}
                      </Badge>
                    ))}
                  </div>
                </StaggerItem>
              )}

              {aiBrief.recommendedOpening && (
                <StaggerItem>
                  <p className="mb-1.5 flex items-center gap-1.5 text-xs font-medium uppercase tracking-wide text-muted-foreground">
                    <Target className="h-3.5 w-3.5" />
                    How they&rsquo;ll open the conversation
                  </p>
                  <p className="text-sm italic leading-relaxed text-foreground">
                    &ldquo;{aiBrief.recommendedOpening}&rdquo;
                  </p>
                </StaggerItem>
              )}
            </Stagger>
          </Card>
        </FadeIn>
      )}

      {/* Decision readiness chip (engine-computed) */}
      {decision && (
        <FadeIn delay={0.24} className="mt-4">
          <Card className="flex flex-col gap-3 p-4 sm:flex-row sm:items-center sm:justify-between sm:gap-4">
            <div className="flex items-center gap-3">
              <div className="flex flex-col">
                <span className="text-xs font-medium uppercase tracking-wide text-muted-foreground">
                  Your readiness
                </span>
                <span className="font-display text-lg font-semibold tabular-nums text-foreground">
                  <AnimatedNumber value={decision.readiness} duration={1.1} />
                  <span className="text-sm font-normal text-muted-foreground">
                    {" "}
                    / 100
                  </span>
                </span>
              </div>
              <Badge variant={bandVariant(decision.band)}>
                {BAND_LABEL[decision.band] ?? decision.band}
              </Badge>
            </div>
            {decision.reasoning?.nextBestAction && (
              <p className="max-w-full text-xs leading-relaxed text-muted-foreground sm:max-w-xs sm:text-right">
                {decision.reasoning.nextBestAction}
              </p>
            )}
          </Card>
        </FadeIn>
      )}

      <FadeIn delay={0.3} className="mt-6 flex justify-center">
        <Button variant="outline" className="gap-1.5" onClick={onBackToExplore}>
          Keep exploring while you wait
          <ArrowRight className="h-4 w-4" />
        </Button>
      </FadeIn>
    </div>
  );
}
