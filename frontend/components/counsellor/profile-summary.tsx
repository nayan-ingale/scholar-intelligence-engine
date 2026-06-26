"use client";

/**
 * ProfileSummary — the student's identity + funnel position (detail left col).
 * =============================================================================
 * Profile (name, contact, preferences), the current stage badge, the
 * JourneyStepper, and an INTERPRETED read of the conversation-derived signals
 * from `SignalsSummary`. We never show bare numbers or raw enums here: the
 * engagement/trust/confidence triad becomes one plain-language posture sentence
 * (how to approach the call) and concerns become ranked human reads (HIGH-first,
 * NONE/LOW de-emphasised) via ./interpret. The raw 0–100 meters are kept as a
 * subtle secondary detail so nothing is lost, but the LEAD is always the human
 * sentence. All fields are optional in the DTO, so every line self-hides when
 * absent.
 */

import * as React from "react";
import {
  Banknote,
  Flag,
  GraduationCap,
  Mail,
  MapPin,
  MessagesSquare,
} from "lucide-react";

import { cn } from "@/lib/utils";
import {
  Card,
  CardContent,
  CardHeader,
  CardTitle,
} from "@/components/ui/card";
import { Avatar, AvatarFallback } from "@/components/ui/avatar";
import { Separator } from "@/components/ui/separator";
import type { SignalsSummary, StudentProfile } from "@/lib/types";

import { JourneyStepper } from "./journey-stepper";
import { SectionLabel } from "./section";
import { initials, stageLabel } from "./format";
import {
  interpretConcerns,
  interpretPosture,
  toneClasses,
  type SignalRead,
} from "./interpret";

/** A degree-level label → readable form. */
const DEGREE_LABELS: Record<string, string> = {
  BACHELORS: "Bachelor's",
  MASTERS: "Master's",
  PHD: "PhD",
  DIPLOMA: "Diploma",
};

function profileLine(profile: StudentProfile): string {
  const bits = [
    profile.degreeLevel ? DEGREE_LABELS[profile.degreeLevel] : null,
    profile.preferredCourse,
    profile.intake,
  ].filter(Boolean);
  return bits.join(" · ");
}

export interface ProfileSummaryProps {
  profile: StudentProfile;
  currentStage: string;
  journey: string[];
  signals?: SignalsSummary;
  className?: string;
}

export function ProfileSummary({
  profile,
  currentStage,
  journey,
  signals,
  className,
}: ProfileSummaryProps) {
  const sub = profileLine(profile);

  const posture = interpretPosture(signals);
  const concerns = interpretConcerns(signals);

  // The raw triad — kept as a quiet secondary read-out, never the headline.
  const meters: { label: string; value: number }[] = (
    [
      { label: "Engagement", value: signals?.engagementLevel },
      { label: "Trust", value: signals?.trustLevel },
      { label: "Confidence", value: signals?.confidenceLevel },
    ] as { label: string; value?: number }[]
  ).filter((m): m is { label: string; value: number } =>
    typeof m.value === "number",
  );

  const hasSignalRead =
    !!posture || concerns.length > 0 || meters.length > 0;

  return (
    <Card className={cn("overflow-hidden", className)}>
      <CardHeader className="space-y-0 pb-4">
        <div className="flex items-start gap-4">
          <Avatar className="h-14 w-14 border border-border">
            <AvatarFallback className="bg-primary/10 font-display text-base font-semibold text-primary">
              {initials(profile.name)}
            </AvatarFallback>
          </Avatar>
          <div className="min-w-0 flex-1">
            <CardTitle className="truncate text-xl">{profile.name}</CardTitle>
            {sub && (
              <p className="mt-1 truncate text-sm text-muted-foreground">{sub}</p>
            )}
            <span className="mt-2 inline-flex items-center gap-1.5 rounded-full bg-primary/10 px-2.5 py-1 text-xs font-semibold text-primary">
              <Flag className="h-3 w-3" aria-hidden />
              {stageLabel(currentStage)}
            </span>
          </div>
        </div>
      </CardHeader>

      <CardContent className="space-y-5">
        {/* Quick facts */}
        <dl className="grid grid-cols-1 gap-2.5 text-sm">
          {profile.email && (
            <Fact icon={Mail} label="Email" value={profile.email} />
          )}
          {profile.country && (
            <Fact icon={MapPin} label="Country" value={profile.country} />
          )}
          {typeof profile.budgetLpa === "number" && (
            <Fact
              icon={Banknote}
              label="Budget"
              value={`${profile.budgetLpa} LPA`}
            />
          )}
          {profile.preferredCourse && (
            <Fact
              icon={GraduationCap}
              label="Course"
              value={profile.preferredCourse}
            />
          )}
        </dl>

        {/* Interpreted conversation read — plain language, never bare numbers */}
        {hasSignalRead && (
          <>
            <Separator />
            <div className="space-y-3">
              <SectionLabel icon={MessagesSquare}>How to approach</SectionLabel>

              {/* Posture: one human sentence on how to open the conversation */}
              {posture && (
                <div
                  className={cn(
                    "flex items-start gap-2.5 rounded-lg border p-3",
                    toneClasses(posture.tone).border,
                    toneClasses(posture.tone).surface,
                  )}
                >
                  <posture.icon
                    className={cn(
                      "mt-0.5 h-4 w-4 shrink-0",
                      toneClasses(posture.tone).text,
                    )}
                    aria-hidden
                  />
                  <p className="text-sm font-medium leading-snug text-foreground">
                    {posture.sentence}
                  </p>
                </div>
              )}

              {/* Ranked concern reads — HIGH first, each with a what-to-do line */}
              {concerns.length > 0 && (
                <ul className="space-y-2">
                  {concerns.map((read) => (
                    <ConcernReadRow key={read.key} read={read} />
                  ))}
                </ul>
              )}

              {/* Raw triad as a quiet secondary detail */}
              {meters.length > 0 && (
                <details className="group">
                  <summary className="cursor-pointer list-none text-xs font-medium text-muted-foreground transition-colors hover:text-foreground focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring focus-visible:ring-offset-2">
                    <span className="underline-offset-2 group-open:underline">
                      Signal levels
                    </span>
                  </summary>
                  <div className="mt-2.5 space-y-3">
                    {meters.map((m) => (
                      <SignalMeter key={m.label} label={m.label} value={m.value} />
                    ))}
                  </div>
                </details>
              )}
            </div>
          </>
        )}

        {/* Journey */}
        <Separator />
        <div className="space-y-3">
          <SectionLabel>Funnel journey</SectionLabel>
          <JourneyStepper journey={journey} currentStage={currentStage} />
        </div>
      </CardContent>
    </Card>
  );
}

/* ---------------------------------------------------------------------------
 * ConcernReadRow — one interpreted concern: a human title + the move to make.
 * Critical/watch reads lead with their tone; positive reads are de-emphasised.
 * ------------------------------------------------------------------------ */
function ConcernReadRow({ read }: { read: SignalRead }) {
  const tone = toneClasses(read.tone);
  const muted = read.severity === "positive" || read.severity === "neutral";
  return (
    <li
      className={cn(
        "flex items-start gap-2.5 rounded-lg border p-3",
        muted ? "border-border bg-background/60" : cn(tone.border, tone.surface),
      )}
    >
      <read.icon
        className={cn("mt-0.5 h-4 w-4 shrink-0", tone.text)}
        aria-hidden
      />
      <div className="min-w-0">
        <p className="text-sm font-semibold text-foreground">{read.title}</p>
        <p className="mt-0.5 text-xs leading-relaxed text-muted-foreground">
          {read.action}
        </p>
      </div>
    </li>
  );
}

function Fact({
  icon: Icon,
  label,
  value,
}: {
  icon: typeof Mail;
  label: string;
  value: string;
}) {
  return (
    <div className="flex items-center gap-2.5">
      <Icon className="h-4 w-4 shrink-0 text-muted-foreground" aria-hidden />
      <dt className="sr-only">{label}</dt>
      <dd className="truncate text-foreground/90">{value}</dd>
    </div>
  );
}

function SignalMeter({ label, value }: { label: string; value: number }) {
  const v = Math.max(0, Math.min(100, Math.round(value)));
  return (
    <div className="space-y-1">
      <div className="flex items-center justify-between text-xs">
        <span className="text-muted-foreground">{label}</span>
        <span className="font-mono tabular-nums text-foreground/80">{v}</span>
      </div>
      <div className="h-1.5 overflow-hidden rounded-full bg-muted">
        <div
          className="h-full rounded-full bg-primary transition-all duration-700"
          style={{ width: `${v}%` }}
        />
      </div>
    </div>
  );
}
