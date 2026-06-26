"use client";

/**
 * LiveIntelligencePanel — the Leap Advisor's understanding, made visible.
 * =============================================================================
 * A permanent, continuously-updating read of what the advisor knows about the
 * student. It is the "magic" surface of the demo: as the student filters,
 * compares and chats, each field updates with a brief highlight/scale so the
 * *improving understanding* is visibly alive.
 *
 * Fields (LLD §9 conversation/exploration signals):
 *   Country · Budget · Preferred course · Primary concern · Interest level ·
 *   Universities compared · Behaviour summary.
 *
 * Sourcing (see signals.ts → deriveIntelligence):
 *   • Country / Budget / Preferred course → active explore filters (client).
 *   • Universities compared                → the compare tray (count + names).
 *   • Primary concern / Interest / Behaviour → OPTIONAL AI `signals` payload.
 *
 * Graceful fallback: while the AI `signals` seam is absent, the inferred rows
 * show a tasteful "Learning your profile…" shimmer rather than empty cells —
 * and light up the instant the signal arrives.
 *
 * Pure presentation: it receives `fields` + `signals` from the page; no fetch.
 */

import * as React from "react";
import { AnimatePresence, motion } from "framer-motion";
import {
  Activity,
  BrainCircuit,
  ChevronDown,
  Sparkles,
  TrendingUp,
} from "lucide-react";

import { cn } from "@/lib/utils";
import { AnimatedNumber } from "@/components/motion";
import {
  interestValue,
  trustValue,
  type AdvisorSignals,
  type IntelligenceField,
} from "./signals";

const MOTION_EASE = [0.22, 1, 0.36, 1] as const;

export interface LiveIntelligencePanelProps {
  fields: IntelligenceField[];
  signals?: AdvisorSignals;
  /** Visible "thinking" pulse while a turn is in flight / understanding updates. */
  isUpdating?: boolean;
  className?: string;
  /** Slimmer paddings + no own border, for embedding inside the mobile sheet. */
  embedded?: boolean;
  /**
   * Subtle student-facing mode: render as a quiet, collapsible "What Leap
   * Advisor understands" touch rather than a prominent analytics panel. The
   * detail (gauge + field rows) folds behind a toggle so the student sees a
   * tasteful hint, not a dashboard. The DEEP intelligence lives on the
   * counsellor side. Starts collapsed.
   */
  collapsible?: boolean;
}

export function LiveIntelligencePanel({
  fields,
  signals,
  isUpdating = false,
  className,
  embedded = false,
  collapsible = false,
}: LiveIntelligencePanelProps) {
  const interest = interestValue(signals);
  const trust = trustValue(signals);

  // Has the advisor learned ANYTHING yet? Drives the header sub-label.
  const knownCount = fields.filter((f) => f.value != null).length;

  // Collapsible (student) mode starts folded — a subtle touch, not a panel.
  const [open, setOpen] = React.useState(!collapsible);

  const body = (
    <>
      {/* Interest gauge — the headline number when the AI knows it */}
      <div
        className={cn(
          "border-b border-border",
          embedded ? "py-3" : "px-4 py-3.5",
        )}
      >
        <InterestGauge interest={interest} trust={trust} />
      </div>

      {/* Field rows */}
      <div
        className={cn(
          "flex-1 space-y-0.5 overflow-y-auto",
          embedded ? "py-1" : "px-2.5 py-2",
        )}
      >
        {fields
          .filter((f) => f.key !== "interest")
          .map((field) => (
            <IntelligenceRow key={field.key} field={field} />
          ))}
      </div>

      {/* Footer reassurance */}
      <footer
        className={cn(
          "border-t border-border text-[11px] leading-relaxed text-muted-foreground/80",
          embedded ? "px-1 pt-3" : "px-4 py-3",
        )}
      >
        This updates live as you chat and explore — and is what your counsellor
        will be briefed on.
      </footer>
    </>
  );

  return (
    <section
      aria-label="What the Leap Advisor understands"
      className={cn(
        "flex flex-col overflow-hidden",
        collapsible ? "h-auto" : "h-full",
        embedded
          ? "bg-transparent"
          : "rounded-2xl border border-border bg-card shadow-soft",
        className,
      )}
    >
      {/* Header — also the collapse toggle in collapsible mode */}
      <HeaderEl
        collapsible={collapsible}
        open={open}
        onToggle={() => setOpen((v) => !v)}
        embedded={embedded}
      >
        <span className="flex h-9 w-9 shrink-0 items-center justify-center rounded-xl bg-primary/12 text-primary">
          <BrainCircuit className="h-[18px] w-[18px]" />
        </span>
        <div className="flex min-w-0 flex-col leading-tight">
          <span className="font-display text-sm font-semibold tracking-tight text-foreground">
            What Leap Advisor understands
          </span>
          <span className="flex items-center gap-1.5 text-[11px] text-muted-foreground">
            <AnimatePresence mode="wait" initial={false}>
              {isUpdating ? (
                <motion.span
                  key="updating"
                  initial={{ opacity: 0 }}
                  animate={{ opacity: 1 }}
                  exit={{ opacity: 0 }}
                  className="inline-flex items-center gap-1.5 text-primary"
                >
                  <Activity className="h-3 w-3 animate-pulse" />
                  Updating…
                </motion.span>
              ) : (
                <motion.span
                  key="known"
                  initial={{ opacity: 0 }}
                  animate={{ opacity: 1 }}
                  exit={{ opacity: 0 }}
                >
                  {knownCount > 0
                    ? collapsible
                      ? `${knownCount} thing${knownCount === 1 ? "" : "s"} learned so far`
                      : "Your live advisor profile"
                    : "Learning as you explore"}
                </motion.span>
              )}
            </AnimatePresence>
          </span>
        </div>
        {collapsible ? (
          <ChevronDown
            className={cn(
              "ml-auto h-4 w-4 text-muted-foreground transition-transform",
              open && "rotate-180",
            )}
            aria-hidden
          />
        ) : (
          <Sparkles className="ml-auto h-4 w-4 text-primary/50" />
        )}
      </HeaderEl>

      {/* Body — always shown when not collapsible; animated open/close otherwise */}
      {collapsible ? (
        <AnimatePresence initial={false}>
          {open && (
            <motion.div
              key="body"
              initial={{ height: 0, opacity: 0 }}
              animate={{ height: "auto", opacity: 1 }}
              exit={{ height: 0, opacity: 0 }}
              transition={{ duration: 0.3, ease: MOTION_EASE }}
              className="overflow-hidden"
            >
              {body}
            </motion.div>
          )}
        </AnimatePresence>
      ) : (
        body
      )}
    </section>
  );
}

/**
 * Header element — a plain header normally; a full-width <button> toggle in
 * collapsible mode (keyboard + focus handled natively).
 */
function HeaderEl({
  collapsible,
  open,
  onToggle,
  embedded,
  children,
}: {
  collapsible: boolean;
  open: boolean;
  onToggle: () => void;
  embedded: boolean;
  children: React.ReactNode;
}) {
  const className = cn(
    "flex w-full items-center gap-2.5 text-left",
    embedded ? "px-1 pb-3" : "bg-brand-wash px-4 py-3.5",
    !open && collapsible ? "border-b-0" : "border-b border-border",
    collapsible &&
      "transition-colors hover:bg-brand-wash/80 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring focus-visible:ring-inset",
  );
  if (collapsible) {
    return (
      <button
        type="button"
        onClick={onToggle}
        aria-expanded={open}
        className={className}
      >
        {children}
      </button>
    );
  }
  return <header className={className}>{children}</header>;
}

/* ---------------------------------------------------------------------------
 * Interest gauge — a tweened 0–100 with a soft progress arc; shimmer until AI.
 * ------------------------------------------------------------------------ */

function InterestGauge({
  interest,
  trust,
}: {
  interest: number | null;
  trust: number | null;
}) {
  if (interest == null) {
    return (
      <div className="flex items-center gap-3">
        <ShimmerDot />
        <div className="flex flex-col gap-1.5">
          <span className="text-[11px] font-medium uppercase tracking-wide text-muted-foreground">
            Interest level
          </span>
          <ShimmerBar className="h-2 w-32" />
        </div>
      </div>
    );
  }

  return (
    <motion.div
      // Re-key on the value so the whole gauge gives a gentle confirm-pulse
      // each time the AI sharpens its read.
      key={interest}
      initial={{ scale: 0.98 }}
      animate={{ scale: 1 }}
      transition={{ duration: 0.35, ease: MOTION_EASE }}
      className="flex items-center gap-3"
    >
      <span className="flex h-11 w-11 shrink-0 items-center justify-center rounded-xl bg-primary/10 text-primary">
        <TrendingUp className="h-5 w-5" />
      </span>
      <div className="min-w-0 flex-1">
        <div className="flex items-baseline justify-between">
          <span className="text-[11px] font-medium uppercase tracking-wide text-muted-foreground">
            Interest level
          </span>
          <span className="font-display text-base font-semibold tabular-nums text-foreground">
            <AnimatedNumber value={interest} duration={0.9} />
            <span className="ml-0.5 text-xs font-normal text-muted-foreground">
              /100
            </span>
          </span>
        </div>
        <div className="mt-1.5 h-2 w-full overflow-hidden rounded-full bg-muted">
          <motion.div
            className="h-full rounded-full bg-primary"
            initial={false}
            animate={{ width: `${interest}%` }}
            transition={{ duration: 0.9, ease: MOTION_EASE }}
          />
        </div>
        {trust != null && (
          <p className="mt-1 text-[10px] text-muted-foreground/80">
            Trust in advice ·{" "}
            <span className="font-medium tabular-nums text-muted-foreground">
              <AnimatedNumber value={trust} duration={0.9} />%
            </span>
          </p>
        )}
      </div>
    </motion.div>
  );
}

/* ---------------------------------------------------------------------------
 * One field row — animates a highlight + scale whenever its value changes.
 * ------------------------------------------------------------------------ */

function IntelligenceRow({ field }: { field: IntelligenceField }) {
  const isBehaviour = field.key === "behaviour";

  return (
    <div
      className={cn(
        "flex gap-3 rounded-lg px-3.5 py-2",
        isBehaviour ? "flex-col" : "items-center justify-between",
      )}
    >
      <span className="shrink-0 text-[11px] font-medium uppercase tracking-wide text-muted-foreground">
        {field.label}
      </span>

      {field.learning ? (
        <ShimmerBar className={cn("h-3.5", isBehaviour ? "w-full" : "w-24")} />
      ) : field.value == null ? (
        <span className="text-sm text-muted-foreground/50">—</span>
      ) : (
        <FieldValue value={field.value} muted={isBehaviour} />
      )}
    </div>
  );
}

/**
 * The value cell. Keyed on `value`, so each time the field changes we replay a
 * brief teal highlight + a gentle scale — the "this just got sharper" cue. The
 * highlight is a dedicated overlay whose opacity tweens 1→0 (reliable, unlike
 * interpolating a CSS-var background), so the flash is always smooth.
 */
function FieldValue({ value, muted }: { value: string; muted?: boolean }) {
  return (
    <span
      className={cn(
        "relative inline-flex min-w-0",
        muted ? "max-w-full" : "max-w-[60%] justify-end",
      )}
    >
      <AnimatePresence mode="popLayout" initial={false}>
        <motion.span
          key={value}
          initial={{ opacity: 0, y: 4, scale: 0.98 }}
          animate={{ opacity: 1, y: 0, scale: 1 }}
          exit={{ opacity: 0, y: -4, position: "absolute" }}
          transition={{ duration: 0.4, ease: MOTION_EASE }}
          className={cn(
            "relative rounded-md px-1.5 text-sm",
            muted
              ? "text-left font-normal leading-relaxed text-foreground/90"
              : "truncate text-right font-medium text-foreground",
          )}
          title={value}
        >
          {/* Brief teal wash that fades out — the change highlight. */}
          <motion.span
            aria-hidden
            initial={{ opacity: 0.9 }}
            animate={{ opacity: 0 }}
            transition={{ duration: 0.7, ease: MOTION_EASE }}
            className="pointer-events-none absolute inset-0 -z-10 rounded-md bg-accent"
          />
          {value}
        </motion.span>
      </AnimatePresence>
    </span>
  );
}

/* ---------------------------------------------------------------------------
 * Shimmer atoms — the "Learning your profile…" affordance (warm, restrained).
 * ------------------------------------------------------------------------ */

function ShimmerBar({ className }: { className?: string }) {
  return (
    <span
      className={cn(
        "relative block overflow-hidden rounded-md bg-muted",
        className,
      )}
    >
      <span className="absolute inset-0 -translate-x-full animate-[shimmer_1.6s_infinite] bg-gradient-to-r from-transparent via-card/70 to-transparent" />
    </span>
  );
}

function ShimmerDot() {
  return (
    <span className="relative flex h-11 w-11 shrink-0 items-center justify-center overflow-hidden rounded-xl bg-muted text-muted-foreground/60">
      <BrainCircuit className="h-5 w-5" />
      <span className="absolute inset-0 -translate-x-full animate-[shimmer_1.6s_infinite] bg-gradient-to-r from-transparent via-card/70 to-transparent" />
    </span>
  );
}
