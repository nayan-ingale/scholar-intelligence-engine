/**
 * Live Intelligence — local signal contract + field derivation.
 * =============================================================================
 * The Leap Advisor's "understanding" of the student is surfaced in the Live
 * Intelligence Panel. Some fields come from CLIENT state (the active explore
 * filters + the compare tray); the richer, AI-inferred fields arrive on an
 * OPTIONAL `signals` payload that the server attaches to the advisor turn /
 * conversation response.
 *
 * ── Why this type lives HERE (not in lib/types) ──────────────────────────────
 * `AdvisorTurnResponse` in lib/ is the FE-SAFE shape and deliberately omits the
 * internal signals (LLD §8: "signals are internal, not returned here"). The
 * server `signals` seam is owned by the lead and will be wired shortly. We must
 * NOT edit lib/, so we define the optional shape locally and read it off the
 * response defensively (see `readSignals`). The panel lights up the instant the
 * field arrives; until then it shows a tasteful "Learning your profile…" state.
 *
 * Shape mirrors the brief + the LLD §9 `StudentInsight` conversation signals
 * (financialConcern, country/coursePreference, trust/engagement levels, summary).
 */

import type {
  ExploreFilters,
  ProductOpportunity,
  UniversityCard,
} from "@/lib/types";
import { BUDGET_OPTIONS } from "./student-utils";

/* ---------------------------------------------------------------------------
 * The optional AI-extracted signal payload (server seam — owned by the lead).
 * Every field is optional so the panel degrades gracefully when absent.
 * ------------------------------------------------------------------------ */
export interface AdvisorSignals {
  /** The student's single biggest worry right now, e.g. "Return on investment". */
  primaryConcern?: string;
  /** 0–100 — how engaged / interested the student is. Tweened in the panel. */
  interestLevel?: number;
  /** 0–100 — how much the student trusts the advice so far. */
  trustLevel?: number;
  /** One-line natural-language read of how the student is behaving. */
  behaviourSummary?: string;
  /** AI-detected financial concern phrasing (overrides nothing; informs the panel). */
  financialConcern?: string;
  /** AI-inferred country preference (may differ from / confirm the filter). */
  countryPreference?: string;
  /** AI-inferred course preference (may differ from / confirm the filter). */
  coursePreference?: string;
}

/**
 * Defensively read an optional `signals` field off ANY advisor/conversation
 * response without editing lib/. The server seam isn't typed in lib/ yet, so we
 * narrow through `unknown` rather than reach for `any`. Returns `undefined`
 * until the field actually arrives — that drives the panel's shimmer fallback.
 */
export function readSignals(source: unknown): AdvisorSignals | undefined {
  if (!source || typeof source !== "object") return undefined;
  const candidate = (source as { signals?: unknown }).signals;
  if (!candidate || typeof candidate !== "object") return undefined;
  return candidate as AdvisorSignals;
}

/**
 * Defensively read a `recommendedOpportunity` off an advisor turn / conversation
 * response. The expanded contract exposes it BOTH at the top level
 * (AdvisorTurnResponse.recommendedOpportunity) and inside the signals digest
 * (signals.recommendedOpportunity); we prefer the top-level one and fall back to
 * the digest. Returns undefined until a usable opportunity arrives.
 */
export function readOpportunity(
  source: unknown,
): ProductOpportunity | undefined {
  if (!source || typeof source !== "object") return undefined;
  const top = (source as { recommendedOpportunity?: unknown })
    .recommendedOpportunity;
  const fromSignals = (
    (source as { signals?: { recommendedOpportunity?: unknown } }).signals ?? {}
  ).recommendedOpportunity;
  const candidate = top ?? fromSignals;
  if (!candidate || typeof candidate !== "object") return undefined;
  const opp = candidate as Partial<ProductOpportunity>;
  if (!opp.title || typeof opp.title !== "string") return undefined;
  return candidate as ProductOpportunity;
}

/* ---------------------------------------------------------------------------
 * Panel field model — the seven rows the Live Intelligence Panel renders.
 * Each field declares whether it is currently "known" (client/AI-resolved) or
 * still "learning" (AI field absent) so the panel can shimmer the right rows.
 * ------------------------------------------------------------------------ */

export type IntelligenceFieldKey =
  | "country"
  | "budget"
  | "course"
  | "concern"
  | "interest"
  | "compared"
  | "behaviour";

export interface IntelligenceField {
  key: IntelligenceFieldKey;
  label: string;
  /** Display text (already formatted). Null when value is unknown/learning. */
  value: string | null;
  /** True for AI-inferred rows still awaiting the `signals` seam → shimmer. */
  learning: boolean;
}

/** Compact "Up to ₹35L / yr"-style budget label from the filter value. */
function formatBudget(budget?: number): string | null {
  if (budget == null) return null;
  const preset = BUDGET_OPTIONS.find((b) => b.value === budget);
  return preset?.label ?? `Up to ₹${budget}L / yr`;
}

/** Short university names for the "Universities Compared" row. */
export function compareNames(compareTray: UniversityCard[]): string[] {
  return compareTray.map((c) => c.university.name);
}

export interface DeriveIntelligenceArgs {
  filters: ExploreFilters;
  compareTray: UniversityCard[];
  signals?: AdvisorSignals;
}

/**
 * Fold client state + the optional AI signals into the ordered field list the
 * panel renders. Country/Budget/Course come straight from filters (with the
 * advisor's inferred preference as a fallback when the filter is empty);
 * Universities Compared from the tray; Concern/Interest/Behaviour from signals.
 */
export function deriveIntelligence({
  filters,
  compareTray,
  signals,
}: DeriveIntelligenceArgs): IntelligenceField[] {
  const country = filters.country ?? signals?.countryPreference ?? null;
  const budget = formatBudget(filters.budget);
  const course = filters.course ?? signals?.coursePreference ?? null;

  const concern = signals?.primaryConcern ?? signals?.financialConcern ?? null;
  const interest =
    typeof signals?.interestLevel === "number" ? signals.interestLevel : null;
  const behaviour = signals?.behaviourSummary ?? null;

  const names = compareNames(compareTray);
  const comparedValue =
    compareTray.length === 0
      ? null
      : `${compareTray.length} · ${names.slice(0, 2).join(", ")}${
          names.length > 2 ? ` +${names.length - 2}` : ""
        }`;

  // AI-sourced rows shimmer ONLY while the whole signals payload is absent —
  // once it arrives, a still-empty field reads as a genuine "—", not a loader.
  const aiAbsent = signals == null;

  return [
    { key: "country", label: "Country", value: country, learning: false },
    { key: "budget", label: "Budget", value: budget, learning: false },
    { key: "course", label: "Preferred course", value: course, learning: false },
    {
      key: "concern",
      label: "Primary concern",
      value: concern,
      learning: aiAbsent && concern == null,
    },
    {
      key: "interest",
      label: "Interest level",
      // The numeric row renders via AnimatedNumber; value here is a sentinel
      // used only for the known/unknown check.
      value: interest != null ? String(interest) : null,
      learning: aiAbsent && interest == null,
    },
    {
      key: "compared",
      label: "Universities compared",
      value: comparedValue,
      learning: false,
    },
    {
      key: "behaviour",
      label: "Behaviour summary",
      value: behaviour,
      learning: aiAbsent && behaviour == null,
    },
  ];
}

/** The numeric interest value (0–100) or null — pulled out for the gauge row. */
export function interestValue(signals?: AdvisorSignals): number | null {
  return typeof signals?.interestLevel === "number"
    ? Math.max(0, Math.min(100, signals.interestLevel))
    : null;
}

/** Optional 0–100 trust value, surfaced as a faint secondary read. */
export function trustValue(signals?: AdvisorSignals): number | null {
  return typeof signals?.trustLevel === "number"
    ? Math.max(0, Math.min(100, signals.trustLevel))
    : null;
}
