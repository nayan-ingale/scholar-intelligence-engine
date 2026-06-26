"use client";

/**
 * MetaChip — a compact icon + label pill used for blocker / owner / channel
 * descriptors across the counsellor surfaces. Token-driven tones only; no raw
 * colours. Kept tiny and dense for the "Leap internal tool" feel.
 */

import * as React from "react";
import type { LucideIcon } from "lucide-react";

import { cn } from "@/lib/utils";

type ChipTone = "neutral" | "primary" | "warning" | "success" | "info" | "risk";

const TONES: Record<ChipTone, string> = {
  neutral: "bg-secondary text-secondary-foreground",
  primary: "bg-primary/10 text-primary",
  warning: "bg-warning/12 text-warning",
  success: "bg-success/12 text-success",
  info: "bg-info/12 text-info",
  risk: "bg-band-risk/12 text-band-risk",
};

export interface MetaChipProps {
  icon?: LucideIcon;
  label: React.ReactNode;
  tone?: ChipTone;
  /** Optional dimmed prefix label, e.g. "Owner". */
  prefix?: string;
  className?: string;
  title?: string;
}

export function MetaChip({
  icon: Icon,
  label,
  tone = "neutral",
  prefix,
  className,
  title,
}: MetaChipProps) {
  return (
    <span
      title={title}
      className={cn(
        "inline-flex items-center gap-1.5 rounded-full px-2.5 py-1 text-xs font-medium",
        TONES[tone],
        className,
      )}
    >
      {Icon && <Icon className="h-3.5 w-3.5 shrink-0" aria-hidden="true" />}
      {prefix && (
        <span className="font-normal opacity-70">{prefix}</span>
      )}
      <span className="truncate">{label}</span>
    </span>
  );
}
