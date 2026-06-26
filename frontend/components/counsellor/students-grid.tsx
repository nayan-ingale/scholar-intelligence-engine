"use client";

/**
 * StudentsGrid — the searchable / filterable directory of ALL students.
 * =============================================================================
 * The Workspace "Students" tab. Where /brief is a ranked vertical WORKLIST
 * ("who to call today"), this is the full DIRECTORY: a responsive grid of
 * scannable student cards that scales to 100 via a search box + two filters
 * (readiness band, primary concern). Clicking a card NAVIGATES to
 * /students/{id} (the master-detail target) — detail is never rendered inline.
 *
 * Each card is scannable at a glance: avatar + name, readiness band + score,
 * the INTERPRETED primary concern (a human phrase, never a raw enum), and a
 * one-line "why now". Interpretation comes from ./interpret so it reads the
 * same as the detail view.
 *
 * Data: the `DecisionSummary[]` queue from useBrief() (the counsellor's full
 * roster, already ranked). Presentational — the workspace passes the list in.
 * Note: DecisionSummary carries no funnel stage, so the card scans on band +
 * interpreted concern + owner; filters follow the same facets.
 */

import * as React from "react";
import Link from "next/link";
import { ArrowUpRight, Search, SlidersHorizontal, Users } from "lucide-react";

import { cn } from "@/lib/utils";
import type { BlockerType, DecisionSummary, ReadinessBand } from "@/lib/types";
import { Avatar, AvatarFallback } from "@/components/ui/avatar";
import { Input } from "@/components/ui/input";
import { Stagger, StaggerItem } from "@/components/motion";

import { ReadinessGauge } from "./readiness-gauge";
import { bandStyle, initials } from "./format";
import {
  businessStatus,
  intelToneClasses,
  opportunityRead,
  whyThisStudent,
} from "./intelligence";
import { EmptyState } from "./state-view";

/* ---------------------------------------------------------------------------
 * Filter option sets — derived from the canonical enums (no magic strings).
 * ------------------------------------------------------------------------ */

const BAND_OPTIONS: { value: ReadinessBand; label: string }[] = [
  { value: "HOT", label: "Hot" },
  { value: "WARM", label: "Warm" },
  { value: "COOL", label: "Cool" },
  { value: "AT_RISK", label: "At risk" },
];

/** Concern (primaryBlocker) filter — excludes NONE; that's the "clear" case. */
const CONCERN_OPTIONS: { value: BlockerType; label: string }[] = [
  { value: "FINANCIAL", label: "Financial" },
  { value: "FAMILY", label: "Family" },
  { value: "COURSE_FIT", label: "Course fit" },
  { value: "DOCUMENTS", label: "Documents" },
  { value: "DISENGAGEMENT", label: "Disengagement" },
  { value: "COUNTRY", label: "Country" },
];

type BandFilter = ReadinessBand | "ALL";
type ConcernFilter = BlockerType | "ALL";

export interface StudentsGridProps {
  students: DecisionSummary[];
  /** True while the underlying brief query is refetching. */
  isFetching?: boolean;
  className?: string;
}

export function StudentsGrid({
  students,
  isFetching,
  className,
}: StudentsGridProps) {
  const [search, setSearch] = React.useState("");
  const [band, setBand] = React.useState<BandFilter>("ALL");
  const [concern, setConcern] = React.useState<ConcernFilter>("ALL");

  const query = search.trim().toLowerCase();

  const filtered = React.useMemo(() => {
    return students.filter((s) => {
      if (band !== "ALL" && s.band !== band) return false;
      if (concern !== "ALL" && s.primaryBlocker !== concern) return false;
      if (query) {
        const haystack = `${s.studentName ?? ""} ${s.nextBestAction ?? ""}`.toLowerCase();
        if (!haystack.includes(query)) return false;
      }
      return true;
    });
  }, [students, band, concern, query]);

  const filtersActive = band !== "ALL" || concern !== "ALL" || query.length > 0;
  const total = students.length;
  const shown = filtered.length;

  return (
    <div className={cn("space-y-5", className)}>
      {/* Controls: search + filters */}
      <div className="flex flex-col gap-3">
        <div className="relative">
          <Search
            className="pointer-events-none absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-muted-foreground"
            aria-hidden
          />
          <Input
            type="search"
            value={search}
            onChange={(e) => setSearch(e.target.value)}
            placeholder="Search students by name or next action…"
            aria-label="Search students"
            className="pl-9"
          />
        </div>

        <div className="flex flex-wrap items-center gap-x-4 gap-y-2">
          <span className="flex items-center gap-1.5 text-xs font-semibold uppercase tracking-[0.12em] text-muted-foreground">
            <SlidersHorizontal className="h-3.5 w-3.5" aria-hidden />
            Filter
          </span>
          <FilterGroup
            label="Band"
            value={band}
            options={BAND_OPTIONS}
            onChange={(v) => setBand(v as BandFilter)}
          />
          <FilterGroup
            label="Concern"
            value={concern}
            options={CONCERN_OPTIONS}
            onChange={(v) => setConcern(v as ConcernFilter)}
          />
        </div>
      </div>

      {/* Result count */}
      <div className="flex items-center justify-between">
        <h2 className="flex items-center gap-1.5 font-display text-sm font-semibold uppercase tracking-wide text-muted-foreground">
          <Users className="h-3.5 w-3.5" aria-hidden />
          All students
        </h2>
        <span className="text-xs text-muted-foreground tabular-nums">
          {filtersActive ? `${shown} of ${total}` : `${total}`}{" "}
          {total === 1 ? "student" : "students"}
          {isFetching && " · refreshing…"}
        </span>
      </div>

      {/* Grid / empty states */}
      {total === 0 ? (
        <EmptyState
          title="No students yet"
          description="Students assigned to you will appear here as they engage with Leap Advisor."
        />
      ) : shown === 0 ? (
        <EmptyState
          title="No students match these filters"
          description="Try clearing the search or filters to see your full roster."
          action={
            <button
              type="button"
              onClick={() => {
                setSearch("");
                setBand("ALL");
                setConcern("ALL");
              }}
              className="rounded-md border border-border bg-card px-3 py-1.5 text-sm font-medium text-foreground transition-colors hover:bg-accent/60 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring focus-visible:ring-offset-2"
            >
              Clear filters
            </button>
          }
        />
      ) : (
        <Stagger className="grid grid-cols-1 gap-4 sm:grid-cols-2 xl:grid-cols-3">
          {filtered.map((student) => (
            <StaggerItem key={student.studentId}>
              <StudentCard student={student} />
            </StaggerItem>
          ))}
        </Stagger>
      )}
    </div>
  );
}

/* ---------------------------------------------------------------------------
 * FilterGroup — a small segmented pill set (All + each option). Accessible:
 * each is a button with aria-pressed; the active one is visually distinct.
 * ------------------------------------------------------------------------ */

function FilterGroup({
  label,
  value,
  options,
  onChange,
}: {
  label: string;
  value: string;
  options: { value: string; label: string }[];
  onChange: (value: string) => void;
}) {
  const all = [{ value: "ALL", label: "All" }, ...options];
  return (
    <div className="flex items-center gap-1.5">
      <span className="sr-only">{label}</span>
      <div
        role="group"
        aria-label={`${label} filter`}
        className="flex flex-wrap items-center gap-1"
      >
        {all.map((opt) => {
          const active = value === opt.value;
          return (
            <button
              key={opt.value}
              type="button"
              onClick={() => onChange(opt.value)}
              aria-pressed={active}
              className={cn(
                "rounded-full px-2.5 py-1 text-xs font-medium transition-colors focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring focus-visible:ring-offset-1",
                active
                  ? "bg-primary text-primary-foreground shadow-soft-sm"
                  : "bg-secondary text-secondary-foreground hover:bg-accent/60",
              )}
            >
              {opt.label}
            </button>
          );
        })}
      </div>
    </div>
  );
}

/* ---------------------------------------------------------------------------
 * StudentCard — one scannable directory card. Links to /students/{id}.
 * ------------------------------------------------------------------------ */

function StudentCard({ student }: { student: DecisionSummary }) {
  const band = bandStyle(student.band);
  const status = businessStatus(student);
  const StatusIcon = status.icon;
  const statusTone = intelToneClasses(status.tone);

  // Two leading rationale bullets keep the directory card scannable; the full
  // rationale + signed contribution breakdown live on the student's view.
  const why = whyThisStudent(student).slice(0, 2);
  // Conversion + urgency are the two reads that matter at directory scale.
  const opportunities = opportunityRead(student).slice(0, 2);

  return (
    <Link
      href={`/students/${student.studentId}`}
      className={cn(
        "group flex h-full flex-col gap-3 rounded-lg border border-border bg-card p-4 shadow-soft-sm",
        "transition-all hover:-translate-y-0.5 hover:border-primary/30 hover:shadow-soft",
        "focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring focus-visible:ring-offset-2",
      )}
    >
      {/* Identity + band */}
      <div className="flex items-start gap-3">
        <Avatar className="h-10 w-10 shrink-0 border border-border">
          <AvatarFallback className="bg-primary/10 text-xs font-semibold text-primary">
            {initials(student.studentName)}
          </AvatarFallback>
        </Avatar>
        <div className="min-w-0 flex-1">
          <p className="truncate font-display text-[15px] font-semibold text-foreground">
            {student.studentName}
          </p>
          <span
            className={cn(
              "mt-1 inline-flex items-center gap-1 rounded-full px-2 py-0.5 text-[10px] font-semibold uppercase tracking-wide",
              band.chip,
            )}
          >
            <band.icon className="h-3 w-3" aria-hidden />
            {band.label} · {Math.round(student.readiness)}
          </span>
        </div>
        <ReadinessGauge value={student.readiness} band={student.band} size="sm" />
      </div>

      {/* Business-language status */}
      <span
        className={cn(
          "inline-flex w-fit items-center gap-1.5 rounded-md px-2 py-1 text-xs font-semibold",
          statusTone.chip,
        )}
      >
        <StatusIcon className="h-3.5 w-3.5" aria-hidden />
        {status.label}
      </span>

      {/* Why this student? — compact rationale */}
      <div className="flex-1">
        <p className="text-[11px] font-semibold uppercase tracking-wide text-muted-foreground">
          Why this student?
        </p>
        <ul className="mt-1.5 space-y-1">
          {why.map((bullet) => {
            const tone = intelToneClasses(bullet.tone);
            return (
              <li
                key={bullet.key}
                className="flex items-start gap-2 text-xs leading-snug text-foreground/90"
              >
                <span
                  className={cn(
                    "mt-1.5 h-1.5 w-1.5 shrink-0 rounded-full",
                    tone.marker,
                  )}
                  aria-hidden
                />
                {bullet.text}
              </li>
            );
          })}
        </ul>
      </div>

      {/* Opportunity framing — conversion · urgency */}
      <div className="flex flex-wrap items-center gap-x-3 gap-y-1.5 border-t border-border pt-2.5">
        {opportunities.map((op) => {
          const tone = intelToneClasses(op.tone);
          const OpIcon = op.icon;
          return (
            <span
              key={op.key}
              title={op.hint}
              className="inline-flex items-center gap-1.5 text-[11px]"
            >
              <OpIcon
                className={cn("h-3.5 w-3.5 shrink-0", tone.text)}
                aria-hidden
              />
              <span className="text-muted-foreground">{op.facet}</span>
              <span className={cn("font-semibold", tone.text)}>{op.value}</span>
            </span>
          );
        })}
        <ArrowUpRight
          className="ml-auto h-4 w-4 text-muted-foreground/50 transition-colors group-hover:text-primary"
          aria-hidden
        />
      </div>
    </Link>
  );
}
