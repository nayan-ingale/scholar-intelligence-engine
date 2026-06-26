/**
 * student-utils — small, pure presentation helpers shared by the Explore +
 * Booking student surfaces. NO data, NO demo fixtures: only formatting,
 * filter-option vocabularies, and label maps. Components own their own data via
 * the lib/ hooks; this file just keeps formatting consistent and DRY.
 */

import type { DegreeLevel } from "@/lib/types";

/* ---------------------------------------------------------------------------
 * Filter option vocabularies for the FilterBar selects. These are UI choices
 * (what a student can pick), not server data — analogous to the seeded login
 * list in lib/auth-storage. Kept here so the bar + page agree on values.
 * ------------------------------------------------------------------------ */

/** Countries the catalog spans (LLD §20: US / UK / Canada / Australia). */
export const COUNTRY_OPTIONS = [
  "United States",
  "United Kingdom",
  "Canada",
  "Australia",
] as const;

/** Broad course families a student filters by (free-text on the wire). */
export const COURSE_OPTIONS = [
  "Computer Science",
  "Data Science",
  "Business Analytics",
  "Mechanical Engineering",
  "Finance",
  "Public Health",
] as const;

export const DEGREE_OPTIONS: { value: DegreeLevel; label: string }[] = [
  { value: "BACHELORS", label: "Bachelors" },
  { value: "MASTERS", label: "Masters" },
  { value: "PHD", label: "PhD" },
  { value: "DIPLOMA", label: "Diploma" },
];

export const INTAKE_OPTIONS = [
  "Fall 2026",
  "Spring 2027",
  "Fall 2027",
] as const;

/**
 * Budget presets in INR lakhs-per-annum (the engine's `budgetLpa` unit). The
 * `value` is the upper bound sent as the `budget` filter; `undefined` = "Any".
 */
export const BUDGET_OPTIONS: { value: number | undefined; label: string }[] = [
  { value: undefined, label: "Any budget" },
  { value: 20, label: "Up to ₹20L / yr" },
  { value: 35, label: "Up to ₹35L / yr" },
  { value: 50, label: "Up to ₹50L / yr" },
  { value: 75, label: "₹50L+ / yr" },
];

export const DEGREE_LABEL: Record<DegreeLevel, string> = {
  BACHELORS: "Bachelors",
  MASTERS: "Masters",
  PHD: "PhD",
  DIPLOMA: "Diploma",
};

/* ---------------------------------------------------------------------------
 * Formatters
 * ------------------------------------------------------------------------ */

const CURRENCY_SYMBOL: Record<string, string> = {
  USD: "$",
  GBP: "£",
  CAD: "C$",
  AUD: "A$",
  EUR: "€",
  INR: "₹",
};

/** Compact tuition label, e.g. "$48,000 / yr". Gracefully handles absent fee. */
export function formatTuition(
  amount?: number,
  currency?: string,
): string {
  if (amount == null || Number.isNaN(amount)) return "Fee on request";
  const symbol = currency ? CURRENCY_SYMBOL[currency] ?? `${currency} ` : "";
  return `${symbol}${amount.toLocaleString("en-US")} / yr`;
}

/** "#12" style rank, or a soft em-dash when unranked. */
export function formatRank(ranking?: number): string {
  return ranking != null ? `#${ranking}` : "Unranked";
}

/** Course duration in a human label, e.g. "24 months". */
export function formatDuration(months?: number): string | null {
  if (months == null) return null;
  return `${months} months`;
}

/** Short, locale-stable time label for a chat row, e.g. "3:42 PM". */
export function formatMessageTime(iso?: string): string {
  if (!iso) return "";
  const date = new Date(iso);
  if (Number.isNaN(date.getTime())) return "";
  return date.toLocaleTimeString("en-US", {
    hour: "numeric",
    minute: "2-digit",
  });
}

/** Two-letter initials for an avatar fallback. */
export function initialsFromName(name?: string | null): string {
  if (!name) return "··";
  return name
    .split(" ")
    .map((part) => part[0])
    .filter(Boolean)
    .slice(0, 2)
    .join("")
    .toUpperCase();
}
