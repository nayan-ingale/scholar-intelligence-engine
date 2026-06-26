"use client";

/**
 * FilterBar — country · budget · course · degree · intake.
 * =============================================================================
 * Controlled: the parent (Explore page) owns the `ExploreFilters` state and
 * passes it down with `onChange`; the bar never fetches. The page feeds the
 * filters straight into `useExplore(filters)`.
 *
 * No shadcn <Select> primitive ships in components/ui, and we must NOT add to
 * it, so each control is a styled native <select> — accessible, keyboard-ready,
 * and consistent with the Input token styling. A FILTER explore-action can be
 * recorded by the page on change (behaviour signal) if desired.
 */

import * as React from "react";
import { AnimatePresence, motion } from "framer-motion";
import { ChevronDown, SlidersHorizontal, X } from "lucide-react";

import { cn } from "@/lib/utils";
import type { DegreeLevel, ExploreFilters } from "@/lib/types";
import { Button } from "@/components/ui/button";
import {
  BUDGET_OPTIONS,
  COUNTRY_OPTIONS,
  COURSE_OPTIONS,
  DEGREE_OPTIONS,
  INTAKE_OPTIONS,
} from "./student-utils";

export interface FilterBarProps {
  filters: ExploreFilters;
  onChange: (next: ExploreFilters) => void;
  className?: string;
}

export function FilterBar({ filters, onChange, className }: FilterBarProps) {
  // Mobile: the select grid collapses behind the header to save vertical space;
  // md+ it's always open (the toggle is md:hidden). Starts collapsed on phones.
  const [open, setOpen] = React.useState(false);

  const set = <K extends keyof ExploreFilters>(
    key: K,
    value: ExploreFilters[K],
  ) => onChange({ ...filters, [key]: value });

  const activeCount = Object.values(filters).filter(
    (v) => v !== undefined && v !== "" && v !== null,
  ).length;

  return (
    <div
      className={cn(
        "rounded-2xl border border-border bg-card p-3 shadow-soft-sm sm:p-4",
        className,
      )}
    >
      <div className="flex items-center gap-2">
        <SlidersHorizontal className="h-4 w-4 text-primary" />
        <span className="text-sm font-semibold text-foreground">Filters</span>
        {activeCount > 0 && (
          <span className="rounded-full bg-primary/10 px-2 py-0.5 text-[11px] font-medium text-primary">
            {activeCount} active
          </span>
        )}

        {activeCount > 0 && (
          <Button
            variant="ghost"
            size="sm"
            className="ml-auto h-9 gap-1 px-2 text-xs text-muted-foreground"
            onClick={() => onChange({})}
          >
            <X className="h-3.5 w-3.5" />
            Clear
          </Button>
        )}

        {/* Mobile-only expand/collapse toggle (≥44px touch target). */}
        <button
          type="button"
          onClick={() => setOpen((v) => !v)}
          aria-expanded={open}
          aria-controls="filter-bar-controls"
          className={cn(
            "inline-flex h-9 items-center gap-1 rounded-md px-2 text-xs font-medium text-primary transition-colors hover:bg-accent md:hidden",
            activeCount > 0 ? "" : "ml-auto",
          )}
        >
          {open ? "Hide" : "Edit"}
          <ChevronDown
            className={cn("h-4 w-4 transition-transform", open && "rotate-180")}
          />
        </button>
      </div>

      <AnimatePresence initial={false}>
        {open && (
          <motion.div
            key="mobile-controls"
            initial={{ height: 0, opacity: 0 }}
            animate={{ height: "auto", opacity: 1 }}
            exit={{ height: 0, opacity: 0 }}
            transition={{ duration: 0.25, ease: [0.22, 1, 0.36, 1] }}
            className="overflow-hidden md:hidden"
          >
            <FilterControls filters={filters} set={set} className="mt-3" />
          </motion.div>
        )}
      </AnimatePresence>

      {/* Desktop: always-visible grid. */}
      <div className="hidden md:block">
        <FilterControls filters={filters} set={set} className="mt-3" />
      </div>
    </div>
  );
}

/* The select grid, shared by the mobile (collapsible) + desktop (static) views. */
function FilterControls({
  filters,
  set,
  className,
}: {
  filters: ExploreFilters;
  set: <K extends keyof ExploreFilters>(
    key: K,
    value: ExploreFilters[K],
  ) => void;
  className?: string;
}) {
  return (
    <div
      id="filter-bar-controls"
      className={cn(
        "grid grid-cols-2 gap-2.5 md:grid-cols-3 lg:grid-cols-5",
        className,
      )}
    >
        <FilterSelect
          label="Country"
          value={filters.country ?? ""}
          onChange={(v) => set("country", v || undefined)}
        >
          <option value="">Any country</option>
          {COUNTRY_OPTIONS.map((c) => (
            <option key={c} value={c}>
              {c}
            </option>
          ))}
        </FilterSelect>

        <FilterSelect
          label="Budget"
          value={filters.budget != null ? String(filters.budget) : ""}
          onChange={(v) => set("budget", v ? Number(v) : undefined)}
        >
          {BUDGET_OPTIONS.map((b) => (
            <option key={b.label} value={b.value != null ? String(b.value) : ""}>
              {b.label}
            </option>
          ))}
        </FilterSelect>

        <FilterSelect
          label="Course"
          value={filters.course ?? ""}
          onChange={(v) => set("course", v || undefined)}
        >
          <option value="">Any course</option>
          {COURSE_OPTIONS.map((c) => (
            <option key={c} value={c}>
              {c}
            </option>
          ))}
        </FilterSelect>

        <FilterSelect
          label="Degree"
          value={filters.degree ?? ""}
          onChange={(v) =>
            set("degree", v ? (v as DegreeLevel) : undefined)
          }
        >
          <option value="">Any degree</option>
          {DEGREE_OPTIONS.map((d) => (
            <option key={d.value} value={d.value}>
              {d.label}
            </option>
          ))}
        </FilterSelect>

        <FilterSelect
          label="Intake"
          value={filters.intake ?? ""}
          onChange={(v) => set("intake", v || undefined)}
        >
          <option value="">Any intake</option>
          {INTAKE_OPTIONS.map((i) => (
            <option key={i} value={i}>
              {i}
            </option>
          ))}
        </FilterSelect>
    </div>
  );
}

/** A single labelled, token-styled native <select>. */
function FilterSelect({
  label,
  value,
  onChange,
  children,
}: {
  label: string;
  value: string;
  onChange: (value: string) => void;
  children: React.ReactNode;
}) {
  return (
    <label className="flex flex-col gap-1">
      <span className="px-0.5 text-[11px] font-medium uppercase tracking-wide text-muted-foreground">
        {label}
      </span>
      <div className="relative">
        <select
          value={value}
          onChange={(e) => onChange(e.target.value)}
          className="h-10 w-full appearance-none rounded-md border border-input bg-card px-3 pr-9 text-sm text-foreground ring-offset-background transition-shadow focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring focus-visible:ring-offset-2"
        >
          {children}
        </select>
        <ChevronDown className="pointer-events-none absolute right-3 top-1/2 h-4 w-4 -translate-y-1/2 text-muted-foreground" />
      </div>
    </label>
  );
}
