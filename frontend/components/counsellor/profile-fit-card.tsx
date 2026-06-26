"use client";

/**
 * ProfileFitCard — Profile Fit + Flexibility Intelligence + Alternative Universities.
 * =============================================================================
 * Three panels in one card:
 *   1. FIT GAUGE — score derived from expectationGap.level, framed positively.
 *   2. FLEXIBILITY INTELLIGENCE — structured badges parsed from profile.flexibility
 *      ("Flexible on Country", "Rigid on USA", etc.) that visibly drive the
 *      alternatives section.
 *   3. ALTERNATIVE UNIVERSITIES — rich decision cards (AlternativeUniCard) that
 *      answer "What should I recommend instead?" without the counsellor thinking.
 */

import * as React from "react";
import { motion } from "framer-motion";
import {
  ArrowLeftRight,
  Building2,
  Gauge,
  Lock,
  ShieldCheck,
  Sparkles,
  Unlock,
} from "lucide-react";

import { cn } from "@/lib/utils";
import {
  Card,
  CardContent,
  CardHeader,
  CardTitle,
} from "@/components/ui/card";
import { AnimatedNumber, FadeIn } from "@/components/motion";
import { SectionLabel } from "./section";
import { AlternativeUniCard } from "./alternative-uni-card";
import type { AlternativeUni, ExpectationGap } from "@/lib/types";

const MOTION_EASE = [0.22, 1, 0.36, 1] as const;

/* -------------------------------------------------------------------------- */
/* Fit tone                                                                     */
/* -------------------------------------------------------------------------- */

interface FitTone {
  score: number;
  label: string;
  text: string;
  stroke: string;
  blurb: string;
}

function fitFromLevel(level: ExpectationGap["level"] | undefined): FitTone {
  switch (level) {
    case "HIGH":
      return {
        score: 90,
        label: "Strong fit",
        text: "text-success",
        stroke: "stroke-success",
        blurb: "Expectations align well with realistic options.",
      };
    case "MEDIUM":
      return {
        score: 63,
        label: "Good fit",
        text: "text-info",
        stroke: "stroke-info",
        blurb: "Mostly aligned — a few expectations to calibrate.",
      };
    case "LOW":
      return {
        score: 38,
        label: "Needs alignment",
        text: "text-warning",
        stroke: "stroke-warning",
        blurb: "Worth gently aligning expectations with strong alternatives.",
      };
    default:
      return {
        score: 0,
        label: "Not yet assessed",
        text: "text-muted-foreground",
        stroke: "stroke-muted-foreground",
        blurb: "Fit will sharpen as the advisor learns more.",
      };
  }
}

function confidenceTone(value: number): {
  label: string;
  text: string;
  bar: string;
} {
  if (value >= 70) return { label: "High", text: "text-success", bar: "bg-success" };
  if (value >= 40) return { label: "Building", text: "text-info", bar: "bg-info" };
  return { label: "Low", text: "text-muted-foreground", bar: "bg-muted-foreground" };
}

/* -------------------------------------------------------------------------- */
/* Flexibility intelligence                                                     */
/* -------------------------------------------------------------------------- */

interface FlexBadge {
  label: string;
  flexible: boolean;
}

/**
 * Parse the free-text `flexibility` string into structured badges.
 * Returns empty array when the string is absent or uninformative.
 */
function parseFlexibility(flexibility?: string | null): FlexBadge[] {
  if (!flexibility?.trim()) return [];
  const f = flexibility.trim();
  const lower = f.toLowerCase();
  const badges: FlexBadge[] = [];

  const isFlexible = (keyword: string) =>
    lower.includes("flexible") || lower.includes("open") || lower.includes("anywhere");
  const isRigid = (keyword: string) =>
    lower.includes("set on") || lower.includes("only") || lower.includes("rigid") || lower.includes("must");

  // Country flexibility
  if (lower.includes("countr") || lower.includes("destination")) {
    const rigid = isRigid("country");
    const flex = isFlexible("country") || (!rigid && lower.includes("open"));
    if (flex) badges.push({ label: "Flexible on Country", flexible: true });
    else if (rigid) badges.push({ label: "Rigid on Country", flexible: false });
  }

  // Specific country rigidity patterns
  const countryMatch = f.match(/set on (\w+)/i) || f.match(/only (\w+)/i);
  if (countryMatch) {
    const country = countryMatch[1];
    if (!["on", "a", "the", "my", "for"].includes(country.toLowerCase())) {
      badges.push({ label: `Rigid on ${country}`, flexible: false });
    }
  }

  // Budget flexibility
  if (lower.includes("budget") || lower.includes("cost") || lower.includes("afford")) {
    const flex = isFlexible("budget") || lower.includes("flexible") || lower.includes("open");
    badges.push({ label: flex ? "Flexible on Budget" : "Rigid on Budget", flexible: flex });
  }

  // University flexibility
  if (lower.includes("universit") || lower.includes("college") || lower.includes("school")) {
    const flex = isFlexible("university") || lower.includes("any") || lower.includes("best fit");
    badges.push({ label: flex ? "Flexible on University" : "Rigid on University", flexible: flex });
  }

  // Generic open/flexible
  if (badges.length === 0 && (lower.includes("flexible") || lower.includes("open"))) {
    badges.push({ label: "Open to Options", flexible: true });
  }

  // Generic rigid/set
  if (badges.length === 0 && (lower.includes("set on") || lower.includes("rigid"))) {
    badges.push({ label: "Strong Preferences", flexible: false });
  }

  return badges;
}

/* -------------------------------------------------------------------------- */
/* Props + main component                                                      */
/* -------------------------------------------------------------------------- */

export interface ProfileFitCardProps {
  expectationGap?: ExpectationGap | null;
  alternativeUniversities?: AlternativeUni[];
  /** Flexibility string from the advisor-extracted profile. */
  flexibility?: string | null;
  confidence?: number;
  reveal?: boolean;
  className?: string;
}

export function ProfileFitCard({
  expectationGap,
  alternativeUniversities,
  flexibility,
  confidence,
  reveal = true,
  className,
}: ProfileFitCardProps) {
  const fit = fitFromLevel(expectationGap?.level);
  const alts = (alternativeUniversities ?? []).filter((a) => a?.name?.trim());
  const flexBadges = parseFlexibility(flexibility);
  const hasConfidence =
    typeof confidence === "number" && Number.isFinite(confidence);
  const conf = hasConfidence
    ? Math.max(0, Math.min(100, Math.round(confidence as number)))
    : 0;
  const confTone = confidenceTone(conf);

  return (
    <Card className={cn("overflow-hidden", className)}>
      <CardHeader className="flex-row items-center justify-between gap-3 space-y-0 border-b border-border bg-muted/30 py-4">
        <div className="flex items-center gap-2">
          <span className="flex h-8 w-8 items-center justify-center rounded-lg bg-primary/10 text-primary">
            <Gauge className="h-4 w-4" />
          </span>
          <div>
            <CardTitle className="text-base">Profile fit</CardTitle>
            <p className="text-xs text-muted-foreground">
              How well expectations match realistic options
            </p>
          </div>
        </div>
        <span
          className={cn(
            "shrink-0 rounded-full px-2.5 py-1 text-xs font-semibold",
            fit.text,
          )}
        >
          {fit.label}
        </span>
      </CardHeader>

      <CardContent className="space-y-5 pt-5">
        {/* Score gauge */}
        <div className="flex items-center gap-4">
          <FitGauge
            score={fit.score}
            stroke={fit.stroke}
            text={fit.text}
            reveal={reveal}
          />
          <div className="min-w-0 flex-1 space-y-1.5">
            <p className="text-sm font-medium leading-relaxed text-foreground">
              {fit.blurb}
            </p>
            {expectationGap?.explanation && (
              <p className="text-sm leading-relaxed text-muted-foreground">
                {expectationGap.explanation}
              </p>
            )}
          </div>
        </div>

        {/* Flexibility Intelligence */}
        {flexBadges.length > 0 && (
          <FadeIn className="space-y-2.5 border-t border-border pt-4">
            <SectionLabel icon={ArrowLeftRight}>
              Flexibility intelligence
            </SectionLabel>
            <div className="flex flex-wrap gap-2">
              {flexBadges.map((badge, i) => (
                <motion.span
                  key={`${badge.label}-${i}`}
                  initial={reveal ? { opacity: 0, scale: 0.9 } : false}
                  animate={{ opacity: 1, scale: 1 }}
                  transition={{ duration: 0.3, ease: MOTION_EASE, delay: 0.04 * i }}
                  className={cn(
                    "inline-flex items-center gap-1.5 rounded-full px-3 py-1 text-xs font-semibold",
                    badge.flexible
                      ? "bg-success/10 text-success"
                      : "bg-warning/10 text-warning",
                  )}
                >
                  {badge.flexible ? (
                    <Unlock className="h-3 w-3 shrink-0" />
                  ) : (
                    <Lock className="h-3 w-3 shrink-0" />
                  )}
                  {badge.label}
                </motion.span>
              ))}
            </div>
            {alts.length > 0 && (
              <p className="text-[11px] leading-relaxed text-muted-foreground">
                {flexBadges.some((b) => b.flexible)
                  ? "Student's flexibility is used to surface better-fit alternatives across countries and budgets."
                  : "Student has strong preferences — alternatives are within their stated constraints."}
              </p>
            )}
          </FadeIn>
        )}

        {/* Alternative universities — rich decision cards */}
        {alts.length > 0 && (
          <FadeIn className="space-y-3 border-t border-border pt-4">
            <div className="flex items-center justify-between">
              <SectionLabel icon={Building2}>
                Alternative universities
              </SectionLabel>
              <span className="text-[11px] text-muted-foreground">
                {alts.length} suggestion{alts.length !== 1 ? "s" : ""}
              </span>
            </div>
            <p className="text-[11px] leading-relaxed text-muted-foreground">
              AI-selected to better match this student's profile, budget and
              flexibility. Each card answers "what should I recommend instead?"
            </p>
            <div className="space-y-3">
              {alts.map((alt, i) => (
                <AlternativeUniCard
                  key={`${alt.name}-${i}`}
                  alt={alt}
                  index={i}
                  reveal={reveal}
                />
              ))}
            </div>
          </FadeIn>
        )}

        {/* No alternatives but LOW gap — explain why */}
        {alts.length === 0 && expectationGap?.level === "LOW" && (
          <FadeIn className="border-t border-border pt-4">
            <div className="flex items-start gap-2.5 rounded-lg border border-warning/20 bg-warning/[0.06] p-3">
              <Sparkles className="mt-0.5 h-4 w-4 shrink-0 text-warning/70" />
              <p className="text-xs leading-relaxed text-muted-foreground">
                Alternatives will appear here once the advisor learns enough
                about the student's profile to suggest better-fit options.
              </p>
            </div>
          </FadeIn>
        )}

        {/* Confidence */}
        {hasConfidence && (
          <div className="flex items-center gap-3 border-t border-border pt-4">
            <ShieldCheck
              className="h-4 w-4 shrink-0 text-muted-foreground"
              aria-hidden
            />
            <div className="flex-1">
              <div className="flex items-center justify-between text-xs">
                <span className="font-medium text-foreground/80">
                  Confidence in this read
                </span>
                <span className={cn("font-semibold tabular-nums", confTone.text)}>
                  {confTone.label} · {conf}%
                </span>
              </div>
              <div className="mt-1.5 h-1.5 overflow-hidden rounded-full bg-muted">
                <motion.div
                  className={cn("h-full rounded-full", confTone.bar)}
                  initial={reveal ? { width: 0 } : false}
                  animate={{ width: `${conf}%` }}
                  transition={{ duration: 0.8, ease: MOTION_EASE }}
                />
              </div>
            </div>
          </div>
        )}
      </CardContent>
    </Card>
  );
}

/* -------------------------------------------------------------------------- */
/* FitGauge                                                                     */
/* -------------------------------------------------------------------------- */

function FitGauge({
  score,
  stroke,
  text,
  reveal,
}: {
  score: number;
  stroke: string;
  text: string;
  reveal: boolean;
}) {
  const size = 84;
  const strokeWidth = 8;
  const r = (size - strokeWidth) / 2;
  const circumference = 2 * Math.PI * r;
  const pct = Math.max(0, Math.min(100, score));
  const offset = circumference - (pct / 100) * circumference;

  return (
    <div
      className="relative shrink-0"
      style={{ width: size, height: size }}
      role="meter"
      aria-valuemin={0}
      aria-valuemax={100}
      aria-valuenow={pct}
      aria-label={`Profile fit score ${pct} of 100`}
    >
      <svg width={size} height={size} className="-rotate-90">
        <circle
          cx={size / 2}
          cy={size / 2}
          r={r}
          fill="none"
          strokeWidth={strokeWidth}
          className="stroke-muted"
        />
        <motion.circle
          cx={size / 2}
          cy={size / 2}
          r={r}
          fill="none"
          strokeWidth={strokeWidth}
          strokeLinecap="round"
          className={cn("origin-center", stroke)}
          strokeDasharray={circumference}
          initial={reveal ? { strokeDashoffset: circumference } : false}
          animate={{ strokeDashoffset: offset }}
          transition={{ duration: 1, ease: [0.22, 1, 0.36, 1] }}
        />
      </svg>
      <div className="absolute inset-0 flex flex-col items-center justify-center">
        {pct > 0 ? (
          <span
            className={cn(
              "font-display text-xl font-semibold tabular-nums",
              text,
            )}
          >
            <AnimatedNumber value={pct} duration={1} />
          </span>
        ) : (
          <Sparkles className="h-5 w-5 text-muted-foreground/50" aria-hidden />
        )}
      </div>
    </div>
  );
}
