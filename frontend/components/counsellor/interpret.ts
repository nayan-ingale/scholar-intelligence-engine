/**
 * interpret.ts — turn the engine's raw signals into a pre-call briefing.
 * =============================================================================
 * The counsellor view's WHOLE PURPOSE is for a counsellor to know — in 30
 * seconds — who the student is, their #1 blocker, and exactly how to open the
 * call. Bare metrics ("Visa: HIGH", "Engagement 70") do not do that. This
 * module is the single source of truth that converts every signal into a HUMAN
 * SENTENCE + a recommended MOVE, with a severity so the UI can rank and de-
 * emphasise. It is PURE: no JSX, no hooks, no side effects — it returns typed
 * descriptors that components render with the existing design tokens.
 *
 * Used by ProfileSummary, AiBriefCard, StudentsGrid and StudentDetailView so
 * the interpretation reads identically everywhere.
 *
 * Colour is expressed as a `tone` enum that maps to design-system token class
 * names at the call site (band-risk / warning / info / success / muted) — never
 * a raw hex. Icons are lucide components.
 */

import {
  CheckCircle2,
  Compass,
  GraduationCap,
  HandCoins,
  Landmark,
  MessageCircleWarning,
  Plane,
  ShieldCheck,
  Sparkles,
  TrendingUp,
  type LucideIcon,
} from "lucide-react";

import type {
  ConcernLevel,
  ReadinessBand,
  SignalsSummary,
} from "@/lib/types";

/* ===========================================================================
 * Shared vocabulary
 * ======================================================================== */

/**
 * How much the counsellor should weight a read:
 *   • critical — a live blocker; address it head-on, often first.
 *   • watch    — present but not dominant; keep it in view.
 *   • positive — a tailwind / non-issue; lean into it (or stop over-indexing).
 *   • neutral  — informational; no action implied.
 */
export type Severity = "critical" | "watch" | "positive" | "neutral";

/** Token-backed tone — maps to className sets at the call site (never hex). */
export type Tone = "danger" | "warning" | "info" | "success" | "muted";

/** Stable sort weight so the most actionable reads always lead. */
const SEVERITY_RANK: Record<Severity, number> = {
  critical: 0,
  watch: 1,
  positive: 2,
  neutral: 3,
};

/** The interpreted read of one signal: a human sentence + what to do about it. */
export interface SignalRead {
  /** Stable key for React lists (never an array index). */
  key: string;
  /** The headline a counsellor scans first, e.g. "Visa is their biggest worry". */
  title: string;
  /** One plain-language sentence explaining the read. */
  sentence: string;
  /** The recommended move — what to actually DO on the call. */
  action: string;
  severity: Severity;
  tone: Tone;
  icon: LucideIcon;
}

/* ===========================================================================
 * Concern interpretation — the heart of Problem 2.
 * Each concern key + level becomes a sentence + a move. NONE/LOW are demoted
 * (LOW becomes a positive "not a blocker" reframing; NONE is dropped entirely).
 * ======================================================================== */

/** The concern fields we interpret, in a stable scan order. */
const CONCERN_KEYS: (keyof SignalsSummary)[] = [
  "visaConcern",
  "financialConcern",
  "roiConcern",
  "placementConcern",
  "courseFitConcern",
  "countryConcern",
];

interface ConcernCopy {
  label: string;
  icon: LucideIcon;
  /** Copy per level. LOW is framed positively (it's effectively a non-blocker). */
  high: { title: string; sentence: string; action: string };
  med: { title: string; sentence: string; action: string };
  low: { title: string; sentence: string; action: string };
}

const CONCERN_COPY: Partial<Record<keyof SignalsSummary, ConcernCopy>> = {
  visaConcern: {
    label: "Visa",
    icon: Plane,
    high: {
      title: "Visa is their biggest worry",
      sentence: "They've raised visa concerns repeatedly.",
      action:
        "Open by addressing Leap's visa success rate before discussing universities.",
    },
    med: {
      title: "Visa is on their mind",
      sentence: "Visa has come up more than once, but it isn't dominating.",
      action: "Have Leap's visa track record ready to reassure them if it surfaces.",
    },
    low: {
      title: "Visa isn't a real blocker",
      sentence: "Visa has barely come up — they're not anxious about it.",
      action: "No need to lead with visa; mention it only if they ask.",
    },
  },
  financialConcern: {
    label: "Financial",
    icon: HandCoins,
    high: {
      title: "Cost is their main blocker",
      sentence: "Affordability is weighing heavily on this decision.",
      action:
        "Lead with loan options and the ROI story before pushing any university.",
    },
    med: {
      title: "Cost is a factor for them",
      sentence: "Budget has come up — it's shaping their shortlist.",
      action: "Be ready to talk financing and scholarships if price comes up.",
    },
    low: {
      title: "Cost isn't a major blocker",
      sentence: "Affordability isn't a big worry for them.",
      action: "Don't over-index on scholarships — focus on fit and outcomes.",
    },
  },
  roiConcern: {
    label: "Return on investment",
    icon: TrendingUp,
    high: {
      title: "They're unsure it'll pay off",
      sentence: "They keep questioning whether the spend is worth it.",
      action: "Walk through placement stats and salary outcomes for their target course.",
    },
    med: {
      title: "ROI is a consideration",
      sentence: "They want to know the degree leads somewhere.",
      action: "Have outcome and alumni data handy to back up the value.",
    },
    low: {
      title: "ROI isn't holding them back",
      sentence: "They're already convinced of the long-term value.",
      action: "Skip the heavy ROI pitch — they're past that question.",
    },
  },
  placementConcern: {
    label: "Placement",
    icon: GraduationCap,
    high: {
      title: "Jobs after the course worry them",
      sentence: "Placement and employability are a recurring concern.",
      action: "Lead with placement rates and career support for their target programme.",
    },
    med: {
      title: "Placement is on their radar",
      sentence: "They've asked about jobs after graduating.",
      action: "Be ready with placement and internship data for the course.",
    },
    low: {
      title: "Placement isn't a worry",
      sentence: "They're comfortable about employability.",
      action: "No need to push placement stats unprompted.",
    },
  },
  courseFitConcern: {
    label: "Course fit",
    icon: Compass,
    high: {
      title: "They're unsure the course fits",
      sentence: "There's real doubt about the specialisation or course choice.",
      action: "Revisit their goals and map the right course before anything else.",
    },
    med: {
      title: "Course fit needs a check",
      sentence: "The course direction isn't fully settled.",
      action: "Confirm the specialisation aligns with their career goal.",
    },
    low: {
      title: "Course direction is clear",
      sentence: "They know what they want to study.",
      action: "Build on their chosen direction — no need to relitigate it.",
    },
  },
  countryConcern: {
    label: "Country",
    icon: Landmark,
    high: {
      title: "Destination is still undecided",
      sentence: "They're torn on which country to study in.",
      action: "Help them narrow the destination before discussing specific schools.",
    },
    med: {
      title: "Country isn't fully settled",
      sentence: "They're weighing a couple of destinations.",
      action: "Compare destinations on cost, visa and outcomes to help them decide.",
    },
    low: {
      title: "Destination is set",
      sentence: "They've decided where they want to go.",
      action: "Move straight to universities in their chosen country.",
    },
  },
};

/** Interpret a single concern level into a SignalRead, or null for NONE. */
function readConcern(
  key: keyof SignalsSummary,
  level: ConcernLevel,
): SignalRead | null {
  const copy = CONCERN_COPY[key];
  if (!copy || !level || level === "NONE") return null;

  if (level === "HIGH") {
    return {
      key,
      ...copy.high,
      severity: "critical",
      tone: "danger",
      icon: copy.icon,
    };
  }
  if (level === "MED") {
    return {
      key,
      ...copy.med,
      severity: "watch",
      tone: "warning",
      icon: copy.icon,
    };
  }
  // LOW → reframed as a positive non-blocker.
  return {
    key,
    ...copy.low,
    severity: "positive",
    tone: "success",
    icon: CheckCircle2,
  };
}

/**
 * Interpret every concern signal into ranked SignalReads.
 * Ordered: critical → watch → positive (NONE dropped). Within a tier, the
 * stable CONCERN_KEYS scan order is preserved.
 */
export function interpretConcerns(signals?: SignalsSummary): SignalRead[] {
  if (!signals) return [];
  const reads: SignalRead[] = [];
  for (const key of CONCERN_KEYS) {
    const level = signals[key] as ConcernLevel | undefined;
    if (!level) continue;
    const read = readConcern(key, level);
    if (read) reads.push(read);
  }
  return reads.sort(
    (a, b) => SEVERITY_RANK[a.severity] - SEVERITY_RANK[b.severity],
  );
}

/**
 * The single most pressing concern read — the card's "why now" / primary
 * worry. Returns the top-ranked critical/watch read, or null if everything is
 * clear. (Positive/neutral reads never become the headline worry.)
 */
export function topConcern(signals?: SignalsSummary): SignalRead | null {
  const reads = interpretConcerns(signals);
  const pressing = reads.find(
    (r) => r.severity === "critical" || r.severity === "watch",
  );
  return pressing ?? null;
}

/* ===========================================================================
 * Conversation posture — engagement / trust / confidence → ONE human sentence.
 * ======================================================================== */

export interface PostureRead {
  /** A single sentence describing how to approach the conversation. */
  sentence: string;
  /** A short stance label, e.g. "Ready for a direct conversation". */
  stance: string;
  severity: Severity;
  tone: Tone;
  icon: LucideIcon;
}

/** Coarse band for a 0–100 signal. */
function level3(v: number): "low" | "mid" | "high" {
  if (v >= 67) return "high";
  if (v >= 34) return "mid";
  return "low";
}

/**
 * Blend engagement + trust + confidence into one approachable read. The
 * sentence is what the counsellor acts on; raw numbers are never shown alone.
 */
export function interpretPosture(signals?: SignalsSummary): PostureRead | null {
  if (!signals) return null;
  const engagement = signals.engagementLevel;
  const trust = signals.trustLevel;
  const confidence = signals.confidenceLevel;

  // Need at least one signal to say anything truthful.
  const present = [engagement, trust, confidence].filter(
    (v): v is number => typeof v === "number",
  );
  if (present.length === 0) return null;

  const eng = typeof engagement === "number" ? level3(engagement) : null;
  const tr = typeof trust === "number" ? level3(trust) : null;

  // High engagement + high trust → warm, direct.
  if (eng === "high" && (tr === "high" || tr === null)) {
    return {
      stance: "Ready for a direct, warm conversation",
      sentence:
        "Highly engaged and trusts the advisor — ready for a direct, warm conversation.",
      severity: "positive",
      tone: "success",
      icon: ShieldCheck,
    };
  }
  // Engaged but trust still building.
  if (eng === "high" && tr === "mid") {
    return {
      stance: "Engaged, still earning trust",
      sentence:
        "Engaged and responsive, but still building trust — be consultative, not pushy.",
      severity: "watch",
      tone: "info",
      icon: Sparkles,
    };
  }
  // Low engagement → re-engage first.
  if (eng === "low") {
    return {
      stance: "Going quiet — re-engage first",
      sentence:
        "Engagement is low — they may be cooling off. Re-open warmly before pitching anything.",
      severity: "critical",
      tone: "danger",
      icon: MessageCircleWarning,
    };
  }
  // Low trust (regardless of engagement) → build rapport.
  if (tr === "low") {
    return {
      stance: "Build rapport first",
      sentence:
        "Trust is still low — lead with listening and a quick win before any recommendation.",
      severity: "watch",
      tone: "warning",
      icon: ShieldCheck,
    };
  }
  // Mid / mixed → steady.
  return {
    stance: "Warming up — keep it consultative",
    sentence:
      "Moderately engaged — keep it consultative and give them room to open up.",
    severity: "neutral",
    tone: "info",
    icon: Sparkles,
  };
}

/* ===========================================================================
 * Readiness score → plain language for its band.
 * ======================================================================== */

export interface ReadinessRead {
  /** e.g. "78 · Warm — close to ready". */
  headline: string;
  /** What the band MEANS for this student. */
  meaning: string;
  /** What the counsellor should do now. */
  action: string;
  tone: Tone;
}

const BAND_READINESS: Record<
  ReadinessBand,
  { word: string; meaning: string; action: string; tone: Tone }
> = {
  HOT: {
    word: "Hot",
    meaning: "ready to commit — the intent is there",
    action:
      "Move to the booking or payment conversation; don't reopen settled questions.",
    tone: "success",
  },
  WARM: {
    word: "Warm",
    meaning: "close to ready — one objection stands between them and a booking",
    action: "Clear their single biggest blocker, then ask for the next step.",
    tone: "warning",
  },
  COOL: {
    word: "Cool",
    meaning: "interested but not convinced yet — still weighing options",
    action: "Focus on building conviction and answering open questions, not closing.",
    tone: "info",
  },
  AT_RISK: {
    word: "At risk",
    meaning: "losing momentum — they may drop off without a touch",
    action: "Re-engage personally and rebuild interest before anything transactional.",
    tone: "danger",
  },
};

/**
 * Explain a readiness score in plain language for its band — what it means and
 * what to do now. `band` is the engine's; we never re-derive the score.
 */
export function interpretReadiness(
  score: number,
  band: ReadinessBand,
): ReadinessRead {
  const v = Math.max(0, Math.min(100, Math.round(score)));
  const b = BAND_READINESS[band] ?? BAND_READINESS.COOL;
  return {
    headline: `${v} · ${b.word} — ${shortBandTag(band)}`,
    meaning: `A readiness of ${v} means they're ${b.meaning}.`,
    action: b.action,
    tone: b.tone,
  };
}

/** A terse tag for the headline tail (kept separate so copy stays tweakable). */
function shortBandTag(band: ReadinessBand): string {
  switch (band) {
    case "HOT":
      return "ready to move";
    case "WARM":
      return "close to ready";
    case "COOL":
      return "still weighing it";
    case "AT_RISK":
      return "needs re-engaging";
    default:
      return "in progress";
  }
}

/* ===========================================================================
 * Tone → token class names. Centralised so every consumer renders the same
 * palette from design tokens (never raw hex). Each field is a LITERAL string
 * so Tailwind's JIT scanner emits the classes.
 * ======================================================================== */

export interface ToneClasses {
  /** Solid text colour. */
  text: string;
  /** Tinted chip surface (wash + text). */
  chip: string;
  /** Card surface border. */
  border: string;
  /** Card surface background wash. */
  surface: string;
  /** Small marker/dot background. */
  dot: string;
}

const TONE_CLASSES: Record<Tone, ToneClasses> = {
  danger: {
    text: "text-band-risk",
    chip: "bg-band-risk/12 text-band-risk",
    border: "border-band-risk/25",
    surface: "bg-band-risk/[0.06]",
    dot: "bg-band-risk",
  },
  warning: {
    text: "text-warning",
    chip: "bg-warning/12 text-warning",
    border: "border-warning/25",
    surface: "bg-warning/[0.06]",
    dot: "bg-warning",
  },
  info: {
    text: "text-info",
    chip: "bg-info/12 text-info",
    border: "border-info/25",
    surface: "bg-info/[0.06]",
    dot: "bg-info",
  },
  success: {
    text: "text-success",
    chip: "bg-success/12 text-success",
    border: "border-success/25",
    surface: "bg-success/[0.06]",
    dot: "bg-success",
  },
  muted: {
    text: "text-muted-foreground",
    chip: "bg-secondary text-secondary-foreground",
    border: "border-border",
    surface: "bg-muted/40",
    dot: "bg-muted-foreground",
  },
};

export function toneClasses(tone: Tone): ToneClasses {
  return TONE_CLASSES[tone] ?? TONE_CLASSES.muted;
}
