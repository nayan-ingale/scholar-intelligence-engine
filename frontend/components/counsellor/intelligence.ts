/**
 * intelligence.ts — turn the lean queue DTO into Decision Intelligence.
 * =============================================================================
 * The Daily Brief queue ships only the compact `DecisionSummary` (readiness,
 * band, primaryBlocker, recommendedOwner, nextBestAction). This module is the
 * single source of truth that INTERPRETS those existing engine outputs into the
 * counsellor-facing intelligence the dashboard shows:
 *
 *   • whyThisStudent  — the compact "⚠ Why this student?" rationale bullets.
 *   • businessStatus  — the one-phrase business read ("Ready to convert",
 *                       "Needs attention") that leads each card.
 *   • opportunityRead — rule-based opportunity framing (conversion likelihood,
 *                       urgency, effort) — qualitative, NEVER a fabricated %.
 *   • overnightDigest — the roster-level rollup behind "Today's AI Insights".
 *
 * EVERYTHING here is derived from fields the engine already produced. Nothing is
 * invented: a bullet only appears when the underlying enum/score justifies it.
 * Pure — no JSX, no hooks, no side effects. Components render the descriptors
 * with the existing design tokens (band-* / warning / success / info / muted).
 */

import {
  AlertTriangle,
  CheckCircle2,
  Clock,
  Compass,
  CreditCard,
  FileWarning,
  Flame,
  Gauge,
  HandCoins,
  MessageCircleWarning,
  PhoneOutgoing,
  Target,
  TrendingUp,
  type LucideIcon,
} from "lucide-react";

import type {
  BlockerType,
  DecisionSummary,
  Owner,
  ReadinessBand,
} from "@/lib/types";

/* ===========================================================================
 * Shared tone vocabulary — maps to design tokens at the call site (never hex).
 * ======================================================================== */

export type IntelTone = "positive" | "attention" | "info" | "neutral";

/** A single "why this student?" rationale line. */
export interface WhyBullet {
  /** Stable key for React lists (never an array index). */
  key: string;
  text: string;
  tone: IntelTone;
}

/* ===========================================================================
 * Why this student? — the compact rationale, derived from the engine's read.
 * One bullet per real signal present on the summary: the readiness band, the
 * primary blocker, and (when it adds information) the recommended owner.
 * ======================================================================== */

function readinessBullet(item: DecisionSummary): WhyBullet {
  const score = Math.round(item.readiness);
  switch (item.band) {
    case "HOT":
      return {
        key: "readiness",
        text: `High readiness (${score}/100) — strong intent to move`,
        tone: "positive",
      };
    case "WARM":
      return {
        key: "readiness",
        text: `Warming up (${score}/100) — close to ready`,
        tone: "positive",
      };
    case "AT_RISK":
      return {
        key: "readiness",
        text: `Losing momentum (${score}/100) — may drop off`,
        tone: "attention",
      };
    case "COOL":
    default:
      return {
        key: "readiness",
        text: `Still weighing options (${score}/100)`,
        tone: "info",
      };
  }
}

const BLOCKER_BULLET: Record<BlockerType, { text: string; tone: IntelTone }> = {
  FINANCIAL: { text: "Raised affordability / ROI concerns", tone: "attention" },
  FAMILY: { text: "Family not yet aligned on the decision", tone: "attention" },
  COURSE_FIT: { text: "Unsure the course is the right fit", tone: "attention" },
  DOCUMENTS: { text: "Documents pending (SOP / transcripts)", tone: "attention" },
  DISENGAGEMENT: { text: "Going quiet — engagement is dropping", tone: "attention" },
  COUNTRY: { text: "Destination is still undecided", tone: "attention" },
  NONE: { text: "No blocker flagged — clear path to convert", tone: "positive" },
};

/** The recommended owner only adds a bullet when it implies a routing decision. */
function ownerBullet(owner: Owner): WhyBullet | null {
  switch (owner) {
    case "FINANCE_COUNSELLOR":
      return {
        key: "owner",
        text: "Best handled with a finance counselling conversation",
        tone: "info",
      };
    case "AI_AGENT":
      return {
        key: "owner",
        text: "Can be progressed with an AI follow-up first",
        tone: "info",
      };
    case "COUNSELLOR":
    default:
      return null;
  }
}

/**
 * The "⚠ Why this student?" rationale — 2–3 bullets explaining why the engine
 * surfaced and ranked this student, built from the band, the primary blocker,
 * and the recommended owner. Ordered most-actionable first.
 */
export function whyThisStudent(item: DecisionSummary): WhyBullet[] {
  const bullets: WhyBullet[] = [readinessBullet(item)];

  const blocker = BLOCKER_BULLET[item.primaryBlocker] ?? BLOCKER_BULLET.NONE;
  bullets.push({ key: "blocker", text: blocker.text, tone: blocker.tone });

  const owner = ownerBullet(item.recommendedOwner);
  if (owner) bullets.push(owner);

  // Attention bullets lead; positives/info follow — most actionable first.
  const rank: Record<IntelTone, number> = {
    attention: 0,
    positive: 1,
    info: 2,
    neutral: 3,
  };
  return bullets.sort((a, b) => rank[a.tone] - rank[b.tone]);
}

/* ===========================================================================
 * Business status — the one-phrase founder-language read that leads a card.
 * ======================================================================== */

export interface BusinessStatus {
  label: string;
  tone: IntelTone;
  icon: LucideIcon;
}

/**
 * A single business-language status for the student, blending the readiness
 * band with whether a blocker stands in the way. Premium and sparing — one
 * phrase, not a paragraph.
 */
export function businessStatus(item: DecisionSummary): BusinessStatus {
  const clear = item.primaryBlocker === "NONE";
  switch (item.band) {
    case "HOT":
      return clear
        ? { label: "Ready to convert", tone: "positive", icon: CheckCircle2 }
        : { label: "Ready — one blocker to clear", tone: "positive", icon: Flame };
    case "WARM":
      return { label: "Close to ready", tone: "info", icon: TrendingUp };
    case "COOL":
      return { label: "Building conviction", tone: "neutral", icon: Compass };
    case "AT_RISK":
    default:
      return { label: "Needs attention", tone: "attention", icon: AlertTriangle };
  }
}

/* ===========================================================================
 * Opportunity framing — rule-based, qualitative. NEVER a fabricated ML score.
 * Each read is a label + a tone + an icon, plus a short tooltip explaining the
 * deterministic rule behind it so it stays honest under scrutiny.
 * ======================================================================== */

export interface OpportunityRead {
  key: string;
  /** Founder-language facet name, e.g. "Conversion". */
  facet: string;
  /** Qualitative value, e.g. "High", "Urgent", "Quick win". */
  value: string;
  tone: IntelTone;
  icon: LucideIcon;
  /** Why this read — the deterministic rule, shown on hover. */
  hint: string;
}

/** Estimated conversion likelihood — a qualitative read of the readiness band. */
function conversionRead(band: ReadinessBand): OpportunityRead {
  const map: Record<ReadinessBand, { value: string; tone: IntelTone }> = {
    HOT: { value: "High", tone: "positive" },
    WARM: { value: "Medium–high", tone: "positive" },
    COOL: { value: "Medium", tone: "info" },
    AT_RISK: { value: "Low", tone: "attention" },
  };
  const r = map[band] ?? map.COOL;
  return {
    key: "conversion",
    facet: "Conversion",
    value: r.value,
    tone: r.tone,
    icon: Gauge,
    hint: "Estimated from the engine's readiness band — not a prediction model.",
  };
}

/** Urgency — how time-sensitive the touch is, from the band. */
function urgencyRead(band: ReadinessBand): OpportunityRead {
  const map: Record<ReadinessBand, { value: string; tone: IntelTone }> = {
    AT_RISK: { value: "Urgent", tone: "attention" },
    HOT: { value: "Time-sensitive", tone: "positive" },
    WARM: { value: "This week", tone: "info" },
    COOL: { value: "Flexible", tone: "neutral" },
  };
  const r = map[band] ?? map.COOL;
  return {
    key: "urgency",
    facet: "Urgency",
    value: r.value,
    tone: r.tone,
    icon: Clock,
    hint:
      band === "AT_RISK"
        ? "At-risk students can drop off without a timely touch."
        : band === "HOT"
          ? "Hot intent cools fast — act while the student is engaged."
          : "No immediate time pressure on this student.",
  };
}

/** Effort / time required — read off the blocker's complexity. */
function effortRead(blocker: BlockerType): OpportunityRead {
  switch (blocker) {
    case "NONE":
    case "DOCUMENTS":
      return {
        key: "effort",
        facet: "Effort",
        value: "Quick win",
        tone: "positive",
        icon: CheckCircle2,
        hint: "A short, well-scoped touch should move this student forward.",
      };
    case "DISENGAGEMENT":
      return {
        key: "effort",
        facet: "Effort",
        value: "Re-engage first",
        tone: "attention",
        icon: MessageCircleWarning,
        hint: "Rebuild interest before anything transactional.",
      };
    case "FINANCIAL":
    case "FAMILY":
      return {
        key: "effort",
        facet: "Effort",
        value: "Real conversation",
        tone: "info",
        icon: HandCoins,
        hint: "Needs a considered conversation, not a quick nudge.",
      };
    case "COURSE_FIT":
    case "COUNTRY":
    default:
      return {
        key: "effort",
        facet: "Effort",
        value: "Needs guidance",
        tone: "info",
        icon: Compass,
        hint: "Help the student narrow their direction before next steps.",
      };
  }
}

/**
 * The opportunity framing for a queue card: conversion likelihood, urgency, and
 * the effort/time required. All three are deterministic reads of the band +
 * blocker the engine already produced.
 */
export function opportunityRead(item: DecisionSummary): OpportunityRead[] {
  return [
    conversionRead(item.band),
    urgencyRead(item.band),
    effortRead(item.primaryBlocker),
  ];
}

/* ===========================================================================
 * Overnight digest — the roster-level rollup behind "Today's AI Insights".
 * A count only appears when at least one student matches, so the headline is
 * always an honest summary of the engine's overnight read of the queue.
 * ======================================================================== */

export interface OvernightLine {
  key: string;
  count: number;
  /** Full sentence, e.g. "ready to convert" — rendered after the count. */
  label: string;
  tone: IntelTone;
  icon: LucideIcon;
}

export interface OvernightDigest {
  /** Real count from the brief — students who interacted yesterday. */
  interacted: number;
  /** Total flagged students in today's queue. */
  flagged: number;
  lines: OvernightLine[];
}

/**
 * Roll the ranked queue up into the "Today's AI Insights" lines. Each line is a
 * count of students matching an engine facet (band or blocker). Lines with a
 * zero count are dropped so the summary never shows hollow rows.
 */
export function overnightDigest(
  queue: DecisionSummary[],
  interactedYesterday: number,
): OvernightDigest {
  const count = (pred: (s: DecisionSummary) => boolean) =>
    queue.reduce((n, s) => (pred(s) ? n + 1 : n), 0);

  const candidates: OvernightLine[] = [
    {
      key: "ready",
      count: count((s) => s.band === "HOT"),
      label: "are ready to convert",
      tone: "positive",
      icon: CheckCircle2,
    },
    {
      key: "finance",
      count: count(
        (s) =>
          s.recommendedOwner === "FINANCE_COUNSELLOR" ||
          s.primaryBlocker === "FINANCIAL",
      ),
      label: "need finance counselling",
      tone: "info",
      icon: CreditCard,
    },
    {
      key: "atrisk",
      count: count((s) => s.band === "AT_RISK"),
      label: "are likely to drop off",
      tone: "attention",
      icon: AlertTriangle,
    },
    {
      key: "documents",
      count: count((s) => s.primaryBlocker === "DOCUMENTS"),
      label: "have documents pending",
      tone: "attention",
      icon: FileWarning,
    },
    {
      key: "coursefit",
      count: count((s) => s.primaryBlocker === "COURSE_FIT"),
      label: "are weighing course fit",
      tone: "info",
      icon: Target,
    },
    {
      key: "disengaged",
      count: count((s) => s.primaryBlocker === "DISENGAGEMENT"),
      label: "have gone quiet",
      tone: "attention",
      icon: MessageCircleWarning,
    },
    {
      key: "country",
      count: count((s) => s.primaryBlocker === "COUNTRY"),
      label: "are undecided on country",
      tone: "info",
      icon: Compass,
    },
    {
      key: "ai",
      count: count((s) => s.recommendedOwner === "AI_AGENT"),
      label: "can be progressed by an AI follow-up",
      tone: "neutral",
      icon: PhoneOutgoing,
    },
  ];

  // Keep only non-empty lines, lead with attention, then the largest cohorts.
  const rank: Record<IntelTone, number> = {
    attention: 0,
    positive: 1,
    info: 2,
    neutral: 3,
  };
  const lines = candidates
    .filter((l) => l.count > 0)
    .sort((a, b) => rank[a.tone] - rank[b.tone] || b.count - a.count);

  return { interacted: interactedYesterday, flagged: queue.length, lines };
}

/* ===========================================================================
 * Tone → token class names. Centralised so every consumer renders the same
 * palette from design tokens (never raw hex). Literal strings so Tailwind's
 * JIT scanner emits the classes.
 * ======================================================================== */

export interface IntelToneClasses {
  text: string;
  chip: string;
  dot: string;
  marker: string;
}

const INTEL_TONE_CLASSES: Record<IntelTone, IntelToneClasses> = {
  positive: {
    text: "text-success",
    chip: "bg-success/12 text-success",
    dot: "bg-success",
    marker: "bg-success/70",
  },
  attention: {
    text: "text-band-risk",
    chip: "bg-band-risk/12 text-band-risk",
    dot: "bg-band-risk",
    marker: "bg-band-risk/70",
  },
  info: {
    text: "text-info",
    chip: "bg-info/12 text-info",
    dot: "bg-info",
    marker: "bg-info/70",
  },
  neutral: {
    text: "text-muted-foreground",
    chip: "bg-secondary text-secondary-foreground",
    dot: "bg-muted-foreground",
    marker: "bg-muted-foreground/60",
  },
};

export function intelToneClasses(tone: IntelTone): IntelToneClasses {
  return INTEL_TONE_CLASSES[tone] ?? INTEL_TONE_CLASSES.neutral;
}
