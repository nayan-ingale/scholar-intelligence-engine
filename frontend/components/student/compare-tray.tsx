"use client";

/**
 * CompareTray — pick 2–3 universities → a clean side-by-side comparison.
 * =============================================================================
 * LLD §Phase-3 decision 5: keep this MINIMAL — a docked tray of chosen cards
 * with a "Compare" button that opens a simple attribute table. Deliberately NO
 * admit-chance / no predictive comparison (honesty guardrail) — only the
 * factual attributes already on the DTO (country, rank, degree, fee, duration,
 * intake).
 *
 * The tray itself is controlled by the page (which owns the compare list via
 * the explore DTO's `compareTray`). It emits `onRemove` (toggle a card out) and
 * `onClear`. The comparison opens in a Dialog.
 */

import * as React from "react";
import { GitCompareArrows, X } from "lucide-react";
import { motion, AnimatePresence } from "framer-motion";

import { cn } from "@/lib/utils";
import type { UniversityCard } from "@/lib/types";
import { Button } from "@/components/ui/button";
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogHeader,
  DialogTitle,
} from "@/components/ui/dialog";
import {
  DEGREE_LABEL,
  formatDuration,
  formatRank,
  formatTuition,
} from "./student-utils";

export interface CompareTrayProps {
  items: UniversityCard[];
  /** Max comparable (LLD: 2–3). */
  max?: number;
  onRemove: (card: UniversityCard) => void;
  onClear: () => void;
  className?: string;
}

export function CompareTray({
  items,
  max = 3,
  onRemove,
  onClear,
  className,
}: CompareTrayProps) {
  const [open, setOpen] = React.useState(false);

  return (
    <>
      <AnimatePresence>
        {items.length > 0 && (
          <motion.div
            initial={{ y: 24, opacity: 0 }}
            animate={{ y: 0, opacity: 1 }}
            exit={{ y: 24, opacity: 0 }}
            transition={{ duration: 0.3, ease: [0.22, 1, 0.36, 1] }}
            className={cn(
              // Mobile-FIRST: a docked full-width bottom bar (sits above the
              // "Ask Leap Advisor" FAB — note the right padding clearing it).
              // Desktop (lg+): a centered floating pill inside the column flow.
              "fixed inset-x-0 bottom-0 z-30 border-t border-border bg-card/95 p-3 pb-[max(env(safe-area-inset-bottom),0.75rem)] pr-[5.75rem] shadow-soft-lg backdrop-blur",
              "lg:sticky lg:bottom-4 lg:mx-auto lg:w-full lg:max-w-3xl lg:rounded-2xl lg:border lg:p-3 lg:pr-3",
              className,
            )}
          >
            <div className="flex items-center gap-2.5 sm:gap-3">
              <div className="flex shrink-0 items-center gap-1.5 text-sm font-semibold text-foreground">
                <GitCompareArrows className="h-4 w-4 text-primary" />
                <span className="hidden sm:inline">Compare</span>
                <span className="text-muted-foreground">
                  ({items.length}/{max})
                </span>
              </div>

              {/* Chips — scroll horizontally on narrow phones, no overflow. */}
              <div className="flex flex-1 items-center gap-1.5 overflow-x-auto lg:flex-wrap lg:overflow-visible">
                {items.map((card) => (
                  <span
                    key={card.id}
                    className="inline-flex shrink-0 items-center gap-1 rounded-full border border-border bg-secondary/70 py-1 pl-2.5 pr-1 text-xs font-medium text-secondary-foreground lg:shrink"
                  >
                    <span className="max-w-[7.5rem] truncate sm:max-w-[10rem]">
                      {card.university.name}
                    </span>
                    <button
                      type="button"
                      aria-label={`Remove ${card.university.name} from compare`}
                      onClick={() => onRemove(card)}
                      className="flex h-6 w-6 items-center justify-center rounded-full text-muted-foreground transition-colors hover:bg-border hover:text-foreground"
                    >
                      <X className="h-3.5 w-3.5" />
                    </button>
                  </span>
                ))}
              </div>

              <Button
                variant="ghost"
                size="sm"
                className="hidden h-9 px-2 text-xs text-muted-foreground sm:inline-flex"
                onClick={onClear}
              >
                Clear
              </Button>
              <Button
                size="sm"
                className="h-11 shrink-0 gap-1.5 px-4 sm:h-9 sm:px-3"
                disabled={items.length < 2}
                onClick={() => setOpen(true)}
              >
                Compare {items.length >= 2 ? items.length : ""}
              </Button>
            </div>
            {items.length < 2 && (
              <p className="mt-1.5 px-1 text-[11px] text-muted-foreground">
                Add one more to compare side by side.
              </p>
            )}
          </motion.div>
        )}
      </AnimatePresence>

      <Dialog open={open} onOpenChange={setOpen}>
        <DialogContent className="max-w-3xl">
          <DialogHeader>
            <DialogTitle>Side-by-side comparison</DialogTitle>
            <DialogDescription>
              A factual look at the universities you picked — fees, rank and
              programme details.
            </DialogDescription>
          </DialogHeader>
          <ComparisonTable items={items} />
        </DialogContent>
      </Dialog>
    </>
  );
}

/* ---------------------------------------------------------------------------
 * The attribute table
 * ------------------------------------------------------------------------ */

type Row = {
  label: string;
  value: (card: UniversityCard) => React.ReactNode;
};

const ROWS: Row[] = [
  { label: "Course", value: (c) => c.course?.name ?? "—" },
  {
    label: "Degree",
    value: (c) => (c.course ? DEGREE_LABEL[c.course.degreeLevel] : "—"),
  },
  { label: "Country", value: (c) => c.university.country },
  { label: "Location", value: (c) => c.university.location ?? "—" },
  { label: "World rank", value: (c) => formatRank(c.university.ranking) },
  {
    label: "Tuition / yr",
    value: (c) => formatTuition(c.course?.tuitionPerYear, c.course?.currency),
  },
  {
    label: "Duration",
    value: (c) => formatDuration(c.course?.durationMonths) ?? "—",
  },
  { label: "Intake", value: (c) => c.course?.intake ?? "—" },
];

function ComparisonTable({ items }: { items: UniversityCard[] }) {
  if (items.length === 0) {
    return (
      <p className="py-8 text-center text-sm text-muted-foreground">
        Nothing to compare yet.
      </p>
    );
  }

  return (
    <div className="overflow-x-auto">
      <table className="w-full min-w-[34rem] border-collapse text-sm">
        <thead>
          <tr>
            <th className="w-32 px-2 py-2 text-left text-xs font-medium uppercase tracking-wide text-muted-foreground" />
            {items.map((card) => (
              <th
                key={card.id}
                className="px-3 py-2 text-left align-bottom font-display text-sm font-semibold tracking-tight text-foreground"
              >
                {card.university.name}
              </th>
            ))}
          </tr>
        </thead>
        <tbody>
          {ROWS.map((row, idx) => (
            <tr
              key={row.label}
              className={cn(
                "border-t border-border",
                idx % 2 === 1 && "bg-muted/30",
              )}
            >
              <td className="px-2 py-2.5 text-xs font-medium uppercase tracking-wide text-muted-foreground">
                {row.label}
              </td>
              {items.map((card) => (
                <td
                  key={card.id}
                  className="px-3 py-2.5 tabular-nums text-foreground"
                >
                  {row.value(card)}
                </td>
              ))}
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}
