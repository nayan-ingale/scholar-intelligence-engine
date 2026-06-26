"use client";

/**
 * UniversityCard — one result in the Explore grid.
 * =============================================================================
 * Shows university · course · country · fee · rank, plus the Decision-layer
 * display hints from the DTO:
 *   • `highlighted` → a teal glow + an "AI pick" badge (engine-favoured). When a
 *     card BECOMES highlighted after a live re-rank, the glow pulses once so the
 *     reaction reads clearly to an audience.
 *   • `rankReason`  → shown inline as a "why" subtitle on highlighted cards AND
 *     in a tooltip on the badge (so the AI's reasoning is visible, not hidden).
 *
 * Actions COMPARE / SHORTLIST / REMOVE are emitted upward via `onAction` (the
 * page records them through useExploreAction and owns the compare-tray cap).
 * The card reflects shortlisted / inCompareTray straight from the card DTO so
 * it stays in sync after invalidation.
 *
 * Designed to be wrapped by a framer-motion `layout` item in the grid so it
 * animates when the live listing reorders.
 */

import * as React from "react";
import { motion } from "framer-motion";
import {
  Check,
  GitCompareArrows,
  MapPin,
  Sparkles,
  Star,
  Trophy,
  X,
} from "lucide-react";

import { cn } from "@/lib/utils";
import type { ExploreActionType, UniversityCard as UniversityCardDTO } from "@/lib/types";
import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import {
  Tooltip,
  TooltipContent,
  TooltipTrigger,
} from "@/components/ui/tooltip";
import { DEGREE_LABEL, formatRank, formatTuition } from "./student-utils";

const MOTION_EASE = [0.22, 1, 0.36, 1] as const;
/** Soft teal glow used for the "just got highlighted" pulse (token-derived). */
const GLOW_ON = "0 0 0 3px hsl(var(--primary) / 0.18), var(--shadow-soft)";
const GLOW_OFF = "0 0 0 0px hsl(var(--primary) / 0), var(--shadow-soft-sm)";

/** Actions a card can emit (FILTER is bar-only, so excluded here). */
export type CardAction = Exclude<ExploreActionType, "FILTER">;

export interface UniversityCardProps {
  card: UniversityCardDTO;
  onAction: (action: CardAction, card: UniversityCardDTO) => void;
  /** True when the compare tray is full and this card isn't in it. */
  compareDisabled?: boolean;
  /** Disable all action buttons (e.g. an action is mid-flight). */
  busy?: boolean;
}

export function UniversityCard({
  card,
  onAction,
  compareDisabled = false,
  busy = false,
}: UniversityCardProps) {
  const { university, course, highlighted, rankReason } = card;

  return (
    <motion.div
      // Animate the glow whenever `highlighted` flips so a live re-rank visibly
      // "lights up" the card; settles to a static ring while it stays a pick.
      initial={false}
      animate={{ boxShadow: highlighted ? GLOW_ON : GLOW_OFF }}
      transition={{ duration: 0.5, ease: MOTION_EASE }}
      className={cn(
        "group relative flex h-full flex-col overflow-hidden rounded-lg border bg-card p-5 text-card-foreground",
        highlighted ? "border-primary/40 ring-1 ring-primary/20" : "border-border",
      )}
    >
      {/* Soft teal wash behind highlighted cards */}
      {highlighted && (
        <span
          aria-hidden
          className="pointer-events-none absolute inset-x-0 top-0 h-24 bg-gradient-to-b from-primary/[0.06] to-transparent"
        />
      )}

      {/* AI pick badge + rankReason tooltip */}
      {highlighted && (
        <div className="relative mb-3 flex items-center gap-2">
          <Tooltip>
            <TooltipTrigger asChild>
              <span
                tabIndex={0}
                role="note"
                className="inline-flex cursor-help items-center gap-1.5 rounded-full bg-primary/12 px-2.5 py-1 text-[11px] font-semibold text-primary outline-none focus-visible:ring-2 focus-visible:ring-ring focus-visible:ring-offset-1"
              >
                <Sparkles className="h-3.5 w-3.5" />
                AI pick for you
              </span>
            </TooltipTrigger>
            <TooltipContent className="max-w-[15rem] text-center leading-relaxed">
              {rankReason || "Surfaced by the Leap Advisor based on your chat."}
            </TooltipContent>
          </Tooltip>
        </div>
      )}

      {/* Heading: university + course */}
      <div className="relative flex items-start justify-between gap-3">
        <div className="min-w-0 flex-1">
          <h3 className="truncate font-display text-base font-semibold leading-snug tracking-tight text-foreground">
            {university.name}
          </h3>
          {course && (
            <p className="mt-1 line-clamp-2 text-sm text-muted-foreground">
              {course.name}
              {course.degreeLevel && (
                <span className="text-muted-foreground/70">
                  {" · "}
                  {DEGREE_LABEL[course.degreeLevel]}
                </span>
              )}
            </p>
          )}
        </div>
        {card.shortlisted && (
          <Badge variant="success" className="shrink-0 gap-1">
            <Check className="h-3 w-3" />
            Shortlisted
          </Badge>
        )}
      </div>

      {/* The AI's reason this card is surfaced — visible to an audience, not
          buried in a tooltip. Shown only for highlighted cards with a reason. */}
      {highlighted && rankReason && (
        <motion.p
          key={rankReason}
          initial={{ opacity: 0, y: 4 }}
          animate={{ opacity: 1, y: 0 }}
          transition={{ duration: 0.4, ease: MOTION_EASE }}
          className="relative mt-2 flex items-start gap-1.5 rounded-lg bg-primary/[0.06] px-2.5 py-1.5 text-[12.5px] leading-snug text-primary"
        >
          <Sparkles className="mt-0.5 h-3.5 w-3.5 shrink-0" />
          <span>{rankReason}</span>
        </motion.p>
      )}

      {/* Meta: country · rank · fee */}
      <div className="relative mt-4 flex flex-wrap items-center gap-x-4 gap-y-2 text-sm">
        <span className="inline-flex items-center gap-1.5 text-muted-foreground">
          <MapPin className="h-3.5 w-3.5" />
          {university.location
            ? `${university.location}, ${university.country}`
            : university.country}
        </span>
        <span className="inline-flex items-center gap-1.5 text-muted-foreground">
          <Trophy className="h-3.5 w-3.5" />
          {formatRank(university.ranking)}
        </span>
      </div>

      <div className="relative mt-2 flex items-center gap-2">
        <span className="text-[15px] font-semibold tabular-nums text-foreground">
          {formatTuition(course?.tuitionPerYear, course?.currency)}
        </span>
        {typeof card.matchScore === "number" && (
          <span className="inline-flex items-center gap-1 rounded-full bg-secondary px-2 py-0.5 text-[11px] font-medium text-secondary-foreground">
            <Star className="h-3 w-3 text-warning" />
            {Math.round(card.matchScore)}% match
          </span>
        )}
      </div>

      {/* Actions */}
      <div className="relative mt-5 flex items-center gap-1.5 border-t border-border pt-4">
        <IconToggle
          label={card.inCompareTray ? "In compare tray" : "Add to compare"}
          active={!!card.inCompareTray}
          disabled={busy || (compareDisabled && !card.inCompareTray)}
          onClick={() => onAction("COMPARE", card)}
          activeClassName="text-primary"
        >
          <GitCompareArrows className="h-4 w-4" />
        </IconToggle>

        <div className="ml-auto flex items-center gap-1.5">
          {card.shortlisted ? (
            <Button
              variant="ghost"
              size="sm"
              className="h-8 gap-1.5 px-2.5 text-xs text-muted-foreground hover:text-destructive"
              disabled={busy}
              onClick={() => onAction("REMOVE", card)}
            >
              <X className="h-3.5 w-3.5" />
              Remove
            </Button>
          ) : (
            <Button
              variant="outline"
              size="sm"
              className="h-8 gap-1.5 px-3 text-xs"
              disabled={busy}
              onClick={() => onAction("SHORTLIST", card)}
            >
              <Check className="h-3.5 w-3.5" />
              Shortlist
            </Button>
          )}
        </div>
      </div>
    </motion.div>
  );
}

/** A small square icon button that visibly toggles an active state. */
function IconToggle({
  label,
  active,
  disabled,
  onClick,
  activeClassName,
  children,
}: {
  label: string;
  active: boolean;
  disabled?: boolean;
  onClick: () => void;
  activeClassName?: string;
  children: React.ReactNode;
}) {
  return (
    <Button
      variant="ghost"
      size="icon"
      className={cn(
        "h-8 w-8 text-muted-foreground transition-colors hover:text-foreground",
        active && activeClassName,
        active && "bg-accent/60",
      )}
      aria-label={label}
      aria-pressed={active}
      title={label}
      disabled={disabled}
      onClick={onClick}
    >
      {children}
    </Button>
  );
}
