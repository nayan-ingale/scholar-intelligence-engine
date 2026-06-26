"use client";

/**
 * AdvisorProfileCard — the counsellor-validated "Profile Summary".
 * =============================================================================
 * The academic + aspiration profile the Leap Advisor extracted from the
 * student's conversation (`aiBrief.profile` / `signalsSummary`), laid out as a
 * skimmable fact grid:
 *   Education (degree + graduationYear) · CGPA/Percentage · Backlogs · Budget ·
 *   Dream University · Flexibility · English Test (+ score) · Career Goal ·
 *   Motivation.
 *
 * Missing fields are the point, not an afterthought: any value the advisor
 * hasn't learned yet (null, or named in `missingFields`) renders as a soft
 * "Not shared yet" chip — never alarming red — so the counsellor instantly sees
 * what's still worth asking. As the advisor learns a field, it animates in
 * (the value tweens from the chip to a real value via framer-motion).
 *
 * Pure presentation: it receives the profile + the missingFields hint; no fetch.
 */

import * as React from "react";
import { AnimatePresence, motion } from "framer-motion";
import {
  Banknote,
  Compass,
  GraduationCap,
  Heart,
  Languages,
  Layers,
  Sparkles,
  Star,
  Target,
  TrendingUp,
  type LucideIcon,
} from "lucide-react";

import { cn } from "@/lib/utils";
import {
  Card,
  CardContent,
  CardHeader,
  CardTitle,
} from "@/components/ui/card";
import { Badge } from "@/components/ui/badge";
import type { AdvisorStudentProfile } from "@/lib/types";

const MOTION_EASE = [0.22, 1, 0.36, 1] as const;

/**
 * Format an English-test value (+ optional score) into one human string.
 * Treats NONE/UNKNOWN as "no usable value" so the field reads as missing.
 */
function formatEnglish(
  test: AdvisorStudentProfile["englishTest"],
  score: string | null | undefined,
): string | null {
  if (test == null) return null;
  const t = String(test).trim().toUpperCase();
  if (!t || t === "NONE" || t === "UNKNOWN") return null;
  return score?.trim() ? `${t} · ${score.trim()}` : t;
}

/** Compose the Education line from degree + graduation year. */
function formatEducation(p: AdvisorStudentProfile): string | null {
  const bits = [p.degree?.trim() || null, p.graduationYear ? `'${String(p.graduationYear).slice(-2)}` : null]
    .filter(Boolean)
    .join(" · ");
  return bits || null;
}

interface FactDef {
  key: keyof AdvisorStudentProfile | "education" | "english";
  label: string;
  icon: LucideIcon;
  value: string | null;
  /** Wider fields (career goal, motivation) span the full row. */
  wide?: boolean;
}

export interface AdvisorProfileCardProps {
  profile?: AdvisorStudentProfile | null;
  /** Profile keys the advisor still hasn't learned (drives the "ask next" hint). */
  missingFields?: string[];
  /** Cascade the facts in on mount. */
  reveal?: boolean;
  className?: string;
}

export function AdvisorProfileCard({
  profile,
  missingFields,
  reveal = true,
  className,
}: AdvisorProfileCardProps) {
  const facts = React.useMemo<FactDef[]>(() => {
    const p = profile ?? ({} as AdvisorStudentProfile);
    const numeric = (n: number | null | undefined) =>
      typeof n === "number" && Number.isFinite(n) ? n : null;
    return [
      {
        key: "education",
        label: "Education",
        icon: GraduationCap,
        value: formatEducation(p),
      },
      {
        key: "percentageOrCgpa",
        label: "CGPA / %",
        icon: TrendingUp,
        value: p.percentageOrCgpa?.trim() || null,
      },
      {
        key: "backlogs",
        label: "Backlogs",
        icon: Layers,
        value: numeric(p.backlogs) != null ? String(p.backlogs) : null,
      },
      {
        key: "budgetLpa",
        label: "Budget",
        icon: Banknote,
        value: numeric(p.budgetLpa) != null ? `₹${p.budgetLpa}L / yr` : null,
      },
      {
        key: "dreamUniversity",
        label: "Dream university",
        icon: Star,
        value: p.dreamUniversity?.trim() || null,
      },
      {
        key: "flexibility",
        label: "Flexibility",
        icon: Compass,
        value: p.flexibility?.trim() || null,
      },
      {
        key: "english",
        label: "English test",
        icon: Languages,
        value: formatEnglish(p.englishTest, p.englishTestScore),
      },
      {
        key: "careerGoal",
        label: "Career goal",
        icon: Target,
        value: p.careerGoal?.trim() || null,
        wide: true,
      },
      {
        key: "motivation",
        label: "Motivation",
        icon: Heart,
        value: p.motivation?.trim() || null,
        wide: true,
      },
    ];
  }, [profile]);

  const knownCount = facts.filter((f) => f.value != null).length;
  // Friendly "ask next" hint: prefer the backend's missingFields list; else
  // fall back to the fields we can see are empty.
  const askNext = React.useMemo(
    () => buildAskNext(facts, missingFields),
    [facts, missingFields],
  );

  return (
    <Card className={cn("overflow-hidden", className)}>
      <CardHeader className="flex-row items-center justify-between gap-3 space-y-0 border-b border-border bg-muted/30 py-4">
        <div className="flex items-center gap-2">
          <span className="flex h-8 w-8 items-center justify-center rounded-lg bg-primary/10 text-primary">
            <GraduationCap className="h-4 w-4" />
          </span>
          <div>
            <CardTitle className="text-base">Profile summary</CardTitle>
            <p className="text-xs text-muted-foreground">
              What the advisor has learned about this student
            </p>
          </div>
        </div>
        <Badge variant="secondary" className="shrink-0 rounded-full tabular-nums">
          {knownCount}/{facts.length}
        </Badge>
      </CardHeader>

      <CardContent className="pt-5">
        <motion.dl
          key={reveal ? "reveal" : "static"}
          initial={reveal ? "hidden" : false}
          animate="visible"
          variants={{
            hidden: {},
            visible: { transition: { staggerChildren: 0.04 } },
          }}
          className="grid grid-cols-1 gap-x-5 gap-y-3.5 sm:grid-cols-2"
        >
          {facts.map((fact) => (
            <Fact key={String(fact.key)} fact={fact} />
          ))}
        </motion.dl>

        {askNext.length > 0 && (
          <div className="mt-5 flex flex-wrap items-center gap-x-2 gap-y-1.5 border-t border-border pt-4">
            <span className="flex items-center gap-1.5 text-[11px] font-semibold uppercase tracking-wide text-muted-foreground">
              <Sparkles className="h-3.5 w-3.5 text-primary" aria-hidden />
              Worth asking
            </span>
            {askNext.map((label) => (
              <span
                key={label}
                className="rounded-full bg-secondary px-2 py-0.5 text-[11px] font-medium text-secondary-foreground"
              >
                {label}
              </span>
            ))}
          </div>
        )}
      </CardContent>
    </Card>
  );
}

/* ---------------------------------------------------------------------------
 * One fact cell — the value animates in when present; a soft "Not shared yet"
 * chip stands in when the advisor hasn't learned it. The value is keyed so it
 * tweens the moment a previously-missing field gets filled in (the "advisor
 * just learned this" cue).
 * ------------------------------------------------------------------------ */

function Fact({ fact }: { fact: FactDef }) {
  const { icon: Icon, label, value, wide } = fact;
  return (
    <motion.div
      variants={{
        hidden: { opacity: 0, y: 6 },
        visible: { opacity: 1, y: 0, transition: { duration: 0.35, ease: MOTION_EASE } },
      }}
      className={cn("flex items-start gap-2.5", wide && "sm:col-span-2")}
    >
      <span className="mt-0.5 flex h-7 w-7 shrink-0 items-center justify-center rounded-lg bg-secondary text-muted-foreground">
        <Icon className="h-3.5 w-3.5" aria-hidden />
      </span>
      <div className="min-w-0 flex-1">
        <dt className="text-[11px] font-medium uppercase tracking-wide text-muted-foreground">
          {label}
        </dt>
        <dd className="mt-0.5">
          <AnimatePresence mode="wait" initial={false}>
            {value == null ? (
              <motion.span
                key="missing"
                initial={{ opacity: 0 }}
                animate={{ opacity: 1 }}
                exit={{ opacity: 0 }}
                transition={{ duration: 0.25 }}
                className="inline-flex items-center rounded-full bg-muted px-2 py-0.5 text-[11px] font-medium text-muted-foreground/70"
              >
                Not shared yet
              </motion.span>
            ) : (
              <motion.span
                key={value}
                initial={{ opacity: 0, y: 3 }}
                animate={{ opacity: 1, y: 0 }}
                exit={{ opacity: 0 }}
                transition={{ duration: 0.35, ease: MOTION_EASE }}
                className={cn(
                  "block text-sm font-medium text-foreground",
                  wide ? "leading-relaxed" : "truncate",
                )}
                title={typeof value === "string" ? value : undefined}
              >
                {value}
              </motion.span>
            )}
          </AnimatePresence>
        </dd>
      </div>
    </motion.div>
  );
}

/** Human labels for the "worth asking" hint, from missingFields ∪ empty facts. */
const FIELD_LABELS: Record<string, string> = {
  graduationYear: "Graduation year",
  degree: "Degree",
  percentageOrCgpa: "CGPA / %",
  backlogs: "Backlogs",
  educationGapYears: "Education gap",
  budgetLpa: "Budget",
  countryPreference: "Country",
  preferredCourse: "Course",
  intake: "Intake",
  careerGoal: "Career goal",
  motivation: "Motivation",
  englishTest: "English test",
  englishTestScore: "Test score",
  flexibility: "Flexibility",
  dreamUniversity: "Dream university",
};

function buildAskNext(facts: FactDef[], missingFields?: string[]): string[] {
  const out = new Set<string>();
  // Backend-declared missing fields first (most authoritative).
  for (const f of missingFields ?? []) {
    const label = FIELD_LABELS[f];
    if (label) out.add(label);
  }
  // Then any visible fact still empty (so the hint is never stale).
  for (const fact of facts) {
    if (fact.value == null) out.add(fact.label);
  }
  return Array.from(out).slice(0, 6);
}
