/**
 * Counsellor display vocabulary — the single source of truth for how the
 * engine's enum outputs (band / blocker / owner / channel / outcome) render in
 * the counsellor UI. Centralised here so labels, accent classes, and icons
 * never get re-spelled (no magic strings) across QueueCard / DecisionCard /
 * AiBriefCard / OutcomeForm.
 *
 * Colour comes ONLY from design tokens (band-* accents + semantic success/
 * warning/info/destructive) — never raw hex. Icons are lucide components.
 */

import {
  AlertTriangle,
  Ban,
  CalendarClock,
  CalendarX2,
  CircleSlash,
  Compass,
  CreditCard,
  FileWarning,
  Flame,
  GraduationCap,
  HandCoins,
  Mail,
  MessageCircleWarning,
  MessageSquare,
  PhoneCall,
  PhoneOutgoing,
  Snowflake,
  ThermometerSun,
  UserCog,
  Users,
  type LucideIcon,
} from "lucide-react";

import type {
  AdvisorStudentProfile,
  BlockerType,
  Channel,
  Owner,
  OutcomeType,
  ReadinessBand,
  SignalsSummary,
} from "@/lib/types";

/* ---------------------------------------------------------------------------
 * Readiness bands — LLD §12: HOT ≥80 · WARM 60–79 · COOL 40–59 · AT_RISK <40.
 * Each band maps to a `band-*` token (gauge stroke / chip) + a Tailwind class
 * set keyed off that token so opacity modifiers resolve.
 * ------------------------------------------------------------------------ */

export interface BandStyle {
  label: string;
  /** Bare token name, e.g. "band-hot" — for `text-${token}` composition. */
  token: "band-hot" | "band-warm" | "band-cool" | "band-risk";
  /** Solid text colour class. */
  text: string;
  /** Tinted chip surface (bg wash + matching text). */
  chip: string;
  /** Faint dot/marker surface. */
  dot: string;
  icon: LucideIcon;
}

export const BAND_STYLES: Record<ReadinessBand, BandStyle> = {
  HOT: {
    label: "Hot",
    token: "band-hot",
    text: "text-band-hot",
    chip: "bg-band-hot/12 text-band-hot",
    dot: "bg-band-hot",
    icon: Flame,
  },
  WARM: {
    label: "Warm",
    token: "band-warm",
    text: "text-band-warm",
    chip: "bg-band-warm/12 text-band-warm",
    dot: "bg-band-warm",
    icon: ThermometerSun,
  },
  COOL: {
    label: "Cool",
    token: "band-cool",
    text: "text-band-cool",
    chip: "bg-band-cool/12 text-band-cool",
    dot: "bg-band-cool",
    icon: Snowflake,
  },
  AT_RISK: {
    label: "At risk",
    token: "band-risk",
    text: "text-band-risk",
    chip: "bg-band-risk/12 text-band-risk",
    dot: "bg-band-risk",
    icon: AlertTriangle,
  },
};

export function bandStyle(band: ReadinessBand): BandStyle {
  return BAND_STYLES[band] ?? BAND_STYLES.COOL;
}

/** The HSL token reference used for the SVG gauge stroke (style attr, not hex). */
export function bandStroke(band: ReadinessBand): string {
  return `hsl(var(--${bandStyle(band).token}))`;
}

/* ---------------------------------------------------------------------------
 * Primary blockers — the closed set (LLD §12). Short label + one-line meaning
 * + an icon for the chip. NONE renders as a positive "no blocker" state.
 * ------------------------------------------------------------------------ */

export interface BlockerStyle {
  label: string;
  hint: string;
  icon: LucideIcon;
  /** True for the benign "no blocker" case → render in a positive tone. */
  positive?: boolean;
}

export const BLOCKER_STYLES: Record<BlockerType, BlockerStyle> = {
  FINANCIAL: {
    label: "Financial",
    hint: "Affordability / ROI / loan",
    icon: HandCoins,
  },
  FAMILY: {
    label: "Family",
    hint: "Parents not yet convinced",
    icon: Users,
  },
  COURSE_FIT: {
    label: "Course fit",
    hint: "Course / specialisation match",
    icon: GraduationCap,
  },
  DOCUMENTS: {
    label: "Documents",
    hint: "SOP / LOR / transcripts pending",
    icon: FileWarning,
  },
  DISENGAGEMENT: {
    label: "Disengagement",
    hint: "Going quiet / losing momentum",
    icon: MessageCircleWarning,
  },
  COUNTRY: {
    label: "Country",
    hint: "Destination still undecided",
    icon: Compass,
  },
  NONE: {
    label: "No blocker",
    hint: "Clear path — needs a nudge",
    icon: CircleSlash,
    positive: true,
  },
};

export function blockerStyle(blocker: BlockerType): BlockerStyle {
  return BLOCKER_STYLES[blocker] ?? BLOCKER_STYLES.NONE;
}

/* ---------------------------------------------------------------------------
 * Recommended owner — who should act (LLD §12 OwnerChannelRouter).
 * ------------------------------------------------------------------------ */

export interface OwnerStyle {
  label: string;
  icon: LucideIcon;
}

export const OWNER_STYLES: Record<Owner, OwnerStyle> = {
  COUNSELLOR: { label: "Counsellor", icon: UserCog },
  FINANCE_COUNSELLOR: { label: "Finance counsellor", icon: CreditCard },
  AI_AGENT: { label: "AI Agent", icon: PhoneOutgoing },
};

export function ownerStyle(owner: Owner): OwnerStyle {
  return OWNER_STYLES[owner] ?? OWNER_STYLES.COUNSELLOR;
}

/* ---------------------------------------------------------------------------
 * Recommended channel — how to reach out (LLD §12).
 * ------------------------------------------------------------------------ */

export interface ChannelStyle {
  label: string;
  icon: LucideIcon;
}

export const CHANNEL_STYLES: Record<Channel, ChannelStyle> = {
  CALL: { label: "Call", icon: PhoneCall },
  WHATSAPP: { label: "WhatsApp", icon: MessageSquare },
  AI_CALL: { label: "AI Call", icon: PhoneOutgoing },
  EMAIL: { label: "Email", icon: Mail },
};

export function channelStyle(channel: Channel): ChannelStyle {
  return CHANNEL_STYLES[channel] ?? CHANNEL_STYLES.CALL;
}

/* ---------------------------------------------------------------------------
 * Outcomes — what the counsellor logs after acting (learning-loop input).
 * `tone` maps to a Badge variant for consistent semantics.
 * ------------------------------------------------------------------------ */

export type BadgeTone = "default" | "success" | "warning" | "info" | "destructive" | "secondary";

export interface OutcomeStyle {
  label: string;
  hint: string;
  icon: LucideIcon;
  tone: BadgeTone;
}

export const OUTCOME_STYLES: Record<OutcomeType, OutcomeStyle> = {
  BLOCKER_CONFIRMED: {
    label: "Blocker confirmed",
    hint: "The flagged blocker was real",
    icon: AlertTriangle,
    tone: "warning",
  },
  BLOCKER_WRONG: {
    label: "Blocker wrong",
    hint: "The flagged blocker was off",
    icon: Ban,
    tone: "secondary",
  },
  BOOKED: {
    label: "Booked",
    hint: "Booked a session / follow-up",
    icon: CalendarClock,
    tone: "info",
  },
  PAID: {
    label: "Paid",
    hint: "Student made a payment",
    icon: CreditCard,
    tone: "success",
  },
  DROPPED: {
    label: "Dropped",
    hint: "Student dropped off",
    icon: CircleSlash,
    tone: "destructive",
  },
  NO_RESPONSE: {
    label: "No response",
    hint: "Could not reach the student",
    icon: CalendarX2,
    tone: "secondary",
  },
  RESCHEDULED: {
    label: "Rescheduled",
    hint: "Moved to a later slot",
    icon: CalendarClock,
    tone: "info",
  },
};

export function outcomeStyle(type: OutcomeType): OutcomeStyle {
  return OUTCOME_STYLES[type] ?? OUTCOME_STYLES.NO_RESPONSE;
}

/** Stable ordering for the outcome picker. */
export const OUTCOME_ORDER: OutcomeType[] = [
  "BOOKED",
  "PAID",
  "BLOCKER_CONFIRMED",
  "BLOCKER_WRONG",
  "RESCHEDULED",
  "NO_RESPONSE",
  "DROPPED",
];

/* ---------------------------------------------------------------------------
 * Timeline item types — map the free-form `TimelineItem.type` string to an
 * icon + tone so the union timeline reads at a glance.
 * ------------------------------------------------------------------------ */

export interface TimelineStyle {
  icon: LucideIcon;
  /** Tailwind text-colour class for the marker. */
  accent: string;
}

const TIMELINE_STYLES: Record<string, TimelineStyle> = {
  CHAT: { icon: MessageSquare, accent: "text-primary" },
  MESSAGE: { icon: MessageSquare, accent: "text-primary" },
  ADVISOR: { icon: MessageSquare, accent: "text-primary" },
  BOOKING: { icon: CalendarClock, accent: "text-info" },
  APPOINTMENT: { icon: CalendarClock, accent: "text-info" },
  OUTCOME: { icon: AlertTriangle, accent: "text-warning" },
  PAYMENT: { icon: CreditCard, accent: "text-success" },
  PAID: { icon: CreditCard, accent: "text-success" },
  DOCUMENT: { icon: FileWarning, accent: "text-warning" },
  LIKE: { icon: GraduationCap, accent: "text-band-warm" },
  SHORTLIST: { icon: GraduationCap, accent: "text-band-cool" },
  COMPARE: { icon: Compass, accent: "text-band-cool" },
  FILTER: { icon: Compass, accent: "text-muted-foreground" },
  VIEW: { icon: Compass, accent: "text-muted-foreground" },
  MILESTONE: { icon: CalendarClock, accent: "text-primary" },
};

export function timelineStyle(type: string): TimelineStyle {
  const key = (type || "").toUpperCase();
  return (
    TIMELINE_STYLES[key] ?? { icon: MessageSquare, accent: "text-muted-foreground" }
  );
}

/* ---------------------------------------------------------------------------
 * Funnel stages — humanise the SCREAMING_SNAKE stage strings (LLD §6 journey).
 * Falls back to a title-cased version for any unknown stage so it never breaks.
 * ------------------------------------------------------------------------ */

const STAGE_LABELS: Record<string, string> = {
  LOGIN: "Logged in",
  ONBOARDED: "Onboarded",
  DISCOVERY: "Discovery",
  SHORTLISTING: "Shortlisting",
  SHORTLIST_FINALISED: "Shortlist finalised",
  COUNSELLING_BOOKED: "Counselling booked",
  COUNSELLING_DONE: "Counselling done",
  PAYMENT_DONE: "Payment done",
  APPLICATION_STARTED: "Application started",
  DOCUMENTS: "Documents",
  VISA: "Visa",
};

export function stageLabel(stage: string): string {
  if (!stage) return "—";
  const key = stage.toUpperCase();
  if (STAGE_LABELS[key]) return STAGE_LABELS[key];
  return stage
    .toLowerCase()
    .split(/[_\s]+/)
    .map((w) => (w ? w[0].toUpperCase() + w.slice(1) : w))
    .join(" ");
}

/* ---------------------------------------------------------------------------
 * Small shared formatters.
 * ------------------------------------------------------------------------ */

/** Initials for an avatar fallback (max 2 letters). */
export function initials(name?: string): string {
  if (!name) return "?";
  const parts = name.trim().split(/\s+/).filter(Boolean);
  if (parts.length === 0) return "?";
  if (parts.length === 1) return parts[0].slice(0, 2).toUpperCase();
  return (parts[0][0] + parts[parts.length - 1][0]).toUpperCase();
}

/** A relative-time label ("2h ago", "Yesterday", "3d ago") from an ISO string. */
export function relativeTime(iso?: string): string {
  if (!iso) return "";
  const then = new Date(iso).getTime();
  if (Number.isNaN(then)) return "";
  const diffMs = Date.now() - then;
  const min = Math.round(diffMs / 60000);
  if (min < 1) return "Just now";
  if (min < 60) return `${min}m ago`;
  const hrs = Math.round(min / 60);
  if (hrs < 24) return `${hrs}h ago`;
  const days = Math.round(hrs / 24);
  if (days === 1) return "Yesterday";
  if (days < 7) return `${days}d ago`;
  const weeks = Math.round(days / 7);
  if (weeks < 5) return `${weeks}w ago`;
  return new Date(iso).toLocaleDateString(undefined, {
    day: "numeric",
    month: "short",
  });
}

/** A precise day-and-time label for timestamps in detail views. */
export function absoluteTime(iso?: string): string {
  if (!iso) return "";
  const d = new Date(iso);
  if (Number.isNaN(d.getTime())) return "";
  return d.toLocaleString(undefined, {
    day: "numeric",
    month: "short",
    hour: "numeric",
    minute: "2-digit",
  });
}

/** Confidence (0–100) → a coarse qualitative label. */
export function confidenceLabel(confidence: number): string {
  if (confidence >= 80) return "High confidence";
  if (confidence >= 55) return "Medium confidence";
  return "Low confidence";
}

/* ---------------------------------------------------------------------------
 * Profile completeness + read-confidence — used by the Profile Fit card.
 * The advisor's read is only as confident as what it actually knows, so we
 * derive a 0–100 confidence from (a) how many academic profile fields are
 * filled and (b) the density of conversation signals (trust / engagement /
 * a non-empty summary). Deterministic, never fabricated.
 * ------------------------------------------------------------------------ */

/** The academic-profile fields we count toward completeness (0–100). */
const PROFILE_FIELDS: (keyof AdvisorStudentProfile)[] = [
  "graduationYear",
  "degree",
  "percentageOrCgpa",
  "backlogs",
  "budgetLpa",
  "countryPreference",
  "preferredCourse",
  "intake",
  "careerGoal",
  "englishTest",
  "dreamUniversity",
];

/** Share (0–100) of academic profile fields the advisor has actually learned. */
export function profileCompleteness(
  profile?: AdvisorStudentProfile | null,
): number {
  if (!profile) return 0;
  let known = 0;
  for (const key of PROFILE_FIELDS) {
    const v = profile[key];
    if (v == null) continue;
    if (typeof v === "string") {
      const t = v.trim().toUpperCase();
      if (t && t !== "NONE" && t !== "UNKNOWN") known += 1;
    } else if (typeof v === "number") {
      if (Number.isFinite(v)) known += 1;
    } else {
      known += 1;
    }
  }
  return Math.round((known / PROFILE_FIELDS.length) * 100);
}

/**
 * Confidence (0–100) in the advisor's read, blending profile completeness with
 * conversation-signal density. Weighting: profile 60%, signal density 40%.
 */
export function readConfidence(
  profile: AdvisorStudentProfile | null | undefined,
  signals: SignalsSummary | undefined,
): number {
  const completeness = profileCompleteness(profile);

  let signalScore = 0;
  if (signals) {
    if (typeof signals.trustLevel === "number") signalScore += 30;
    if (typeof signals.engagementLevel === "number") signalScore += 30;
    if (typeof signals.confidenceLevel === "number") signalScore += 20;
    if (signals.conversationSummary?.trim()) signalScore += 20;
  }
  signalScore = Math.min(100, signalScore);

  return Math.round(completeness * 0.6 + signalScore * 0.4);
}
