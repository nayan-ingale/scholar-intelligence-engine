"use client";

/**
 * AlternativeUniCard — rich counsellor decision card for one suggested university.
 * =============================================================================
 * Answers "What should I recommend instead?" without the counsellor needing to
 * think. Every card shows:
 *   • University + Country + Course
 *   • Profile Fit · Admit Chance (H/M/L badges)
 *   • Budget Match · Tuition
 *   • Scholarship · Backlog · English test compatibility chips
 *   • ROI · Placement Quality
 *   • Why AI recommended this (primary reason)
 *   • One-line counsellor recommendation
 */

import * as React from "react";
import { motion } from "framer-motion";
import {
  BookOpen,
  CheckCircle2,
  Globe,
  MapPin,
  TrendingUp,
  XCircle,
} from "lucide-react";

import { cn } from "@/lib/utils";
import type { AlternativeUni } from "@/lib/types";

const EASE = [0.22, 1, 0.36, 1] as const;

/* -------------------------------------------------------------------------- */
/* Colour helpers                                                               */
/* -------------------------------------------------------------------------- */

function fitColor(val?: string): string {
  if (val === "High") return "text-success bg-success/10";
  if (val === "Medium") return "text-info bg-info/10";
  return "text-warning bg-warning/10";
}

function admitColor(val?: string): string {
  if (val === "High") return "text-success bg-success/10";
  if (val === "Medium") return "text-info bg-info/10";
  return "text-band-risk bg-band-risk/10";
}

function budgetColor(val?: string): string {
  if (val === "Within budget") return "text-success bg-success/10";
  if (val === "Slightly over") return "text-warning bg-warning/10";
  return "text-band-risk bg-band-risk/10";
}

function roiColor(val?: string): string {
  if (val === "Excellent") return "text-success";
  if (val === "Good") return "text-info";
  return "text-muted-foreground";
}

function placementColor(val?: string): string {
  if (val === "Strong") return "text-success";
  if (val === "Good") return "text-info";
  return "text-muted-foreground";
}

/* -------------------------------------------------------------------------- */
/* CompatChip — tick or cross for boolean compatibility signals               */
/* -------------------------------------------------------------------------- */

function CompatChip({
  label,
  value,
}: {
  label: string;
  value?: boolean | null;
}) {
  if (value == null) return null;
  return (
    <span
      className={cn(
        "inline-flex items-center gap-1 rounded-full px-2 py-0.5 text-[11px] font-medium",
        value
          ? "bg-success/10 text-success"
          : "bg-band-risk/10 text-band-risk",
      )}
    >
      {value ? (
        <CheckCircle2 className="h-3 w-3 shrink-0" />
      ) : (
        <XCircle className="h-3 w-3 shrink-0" />
      )}
      {label}
    </span>
  );
}

/* -------------------------------------------------------------------------- */
/* Main component                                                              */
/* -------------------------------------------------------------------------- */

export interface AlternativeUniCardProps {
  alt: AlternativeUni;
  index: number;
  reveal?: boolean;
}

export function AlternativeUniCard({
  alt,
  index,
  reveal = true,
}: AlternativeUniCardProps) {
  return (
    <motion.div
      initial={reveal ? { opacity: 0, y: 10 } : false}
      animate={{ opacity: 1, y: 0 }}
      transition={{ duration: 0.4, ease: EASE, delay: 0.06 * index }}
      className="overflow-hidden rounded-xl border border-border bg-card shadow-soft-sm"
    >
      {/* Header row — name + location */}
      <div className="flex items-start justify-between gap-3 border-b border-border bg-muted/30 px-4 py-3">
        <div className="min-w-0">
          <p className="truncate text-sm font-semibold text-foreground">
            {alt.name}
          </p>
          <div className="mt-0.5 flex flex-wrap items-center gap-2">
            {alt.country && (
              <span className="flex items-center gap-1 text-[11px] text-muted-foreground">
                <MapPin className="h-3 w-3" />
                {alt.country}
              </span>
            )}
            {alt.course && (
              <span className="flex items-center gap-1 text-[11px] text-muted-foreground">
                <BookOpen className="h-3 w-3" />
                {alt.course}
              </span>
            )}
          </div>
        </div>

        {/* Fit + Admit badges */}
        <div className="flex shrink-0 flex-col gap-1">
          {alt.profileFit && (
            <span
              className={cn(
                "rounded-full px-2 py-0.5 text-[11px] font-semibold",
                fitColor(alt.profileFit),
              )}
            >
              Fit: {alt.profileFit}
            </span>
          )}
          {alt.admitChance && (
            <span
              className={cn(
                "rounded-full px-2 py-0.5 text-[11px] font-semibold",
                admitColor(alt.admitChance),
              )}
            >
              Admit: {alt.admitChance}
            </span>
          )}
        </div>
      </div>

      <div className="space-y-3 px-4 py-3">
        {/* Budget + Tuition row */}
        <div className="flex flex-wrap items-center gap-2">
          {alt.budgetMatch && (
            <span
              className={cn(
                "rounded-full px-2.5 py-1 text-[11px] font-semibold",
                budgetColor(alt.budgetMatch),
              )}
            >
              {alt.budgetMatch}
            </span>
          )}
          {alt.tuitionLpa != null && (
            <span className="text-[12px] text-muted-foreground">
              ₹{alt.tuitionLpa}L / yr tuition
            </span>
          )}
        </div>

        {/* Compatibility chips */}
        <div className="flex flex-wrap gap-1.5">
          <CompatChip label="Scholarship" value={alt.scholarshipAvailable} />
          <CompatChip label="Accepts backlogs" value={alt.backlogCompatible} />
          <CompatChip label="English test" value={alt.englishTestCompatible} />
        </div>

        {/* ROI + Placement Quality */}
        {(alt.roi || alt.placementQuality) && (
          <div className="flex flex-wrap gap-3 text-[12px]">
            {alt.roi && (
              <span className="flex items-center gap-1">
                <TrendingUp className="h-3.5 w-3.5 text-muted-foreground" />
                <span className="text-muted-foreground">ROI:</span>
                <span className={cn("font-semibold", roiColor(alt.roi))}>
                  {alt.roi}
                </span>
              </span>
            )}
            {alt.placementQuality && (
              <span className="flex items-center gap-1">
                <Globe className="h-3.5 w-3.5 text-muted-foreground" />
                <span className="text-muted-foreground">Placements:</span>
                <span
                  className={cn(
                    "font-semibold",
                    placementColor(alt.placementQuality),
                  )}
                >
                  {alt.placementQuality}
                </span>
              </span>
            )}
          </div>
        )}

        {/* Why AI recommended */}
        {alt.reason?.trim() && (
          <div className="rounded-md bg-muted/50 px-3 py-2">
            <p className="text-[11px] font-semibold uppercase tracking-wide text-muted-foreground">
              Why AI recommended
            </p>
            <p className="mt-0.5 text-xs leading-relaxed text-foreground/80">
              {alt.reason}
            </p>
          </div>
        )}

        {/* Counsellor recommendation */}
        {alt.counsellorRecommendation?.trim() && (
          <div className="flex items-start gap-2 rounded-md border border-primary/15 bg-primary/[0.04] px-3 py-2">
            <CheckCircle2 className="mt-0.5 h-3.5 w-3.5 shrink-0 text-primary" />
            <p className="text-xs font-medium leading-relaxed text-foreground">
              {alt.counsellorRecommendation}
            </p>
          </div>
        )}
      </div>
    </motion.div>
  );
}
