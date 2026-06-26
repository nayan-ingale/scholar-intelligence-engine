"use client";

/**
 * DemoBar — presenter-only controls (advance-day / inject).
 * =============================================================================
 * DEMO SAFETY: this renders ONLY when NEXT_PUBLIC_DEMO_TOOLS === "true". It is
 * HIDDEN by default so the judged demo never accidentally exposes simulator
 * controls. The env var is read at build time (NEXT_PUBLIC_*), so a default
 * build ships with the bar entirely absent.
 *
 * Wave-2 can extend the inject control with a student picker + signal select;
 * for the foundation it wires the documented endpoints via the queries layer.
 */

import * as React from "react";
import { CalendarClock, FlaskConical, Loader2 } from "lucide-react";
import { toast } from "sonner";

import { Button } from "@/components/ui/button";
import { Separator } from "@/components/ui/separator";
import { useAdvanceDay } from "@/lib/queries";

export const DEMO_TOOLS_ENABLED =
  process.env.NEXT_PUBLIC_DEMO_TOOLS === "true";

export function DemoBar() {
  // Hard gate — nothing renders unless explicitly enabled.
  if (!DEMO_TOOLS_ENABLED) return null;
  return <DemoBarInner />;
}

function DemoBarInner() {
  const advanceDay = useAdvanceDay({
    onSuccess: (data) => {
      toast.success("Advanced the demo day", {
        description: data?.newDate
          ? `New date: ${data.newDate}`
          : "Snapshots will re-derive.",
      });
    },
    onError: (err) => {
      toast.error("Could not advance day", { description: err.message });
    },
  });

  return (
    <div className="flex items-center gap-3 border-b border-warning/30 bg-warning/10 px-4 py-1.5 text-xs text-warning">
      <span className="inline-flex items-center gap-1.5 font-medium">
        <FlaskConical className="h-3.5 w-3.5" />
        Demo controls
      </span>
      <Separator orientation="vertical" className="h-4 bg-warning/30" />
      <Button
        variant="ghost"
        size="sm"
        className="h-7 gap-1.5 px-2 text-warning hover:bg-warning/15 hover:text-warning"
        onClick={() => advanceDay.mutate()}
        disabled={advanceDay.isPending}
      >
        {advanceDay.isPending ? (
          <Loader2 className="h-3.5 w-3.5 animate-spin" />
        ) : (
          <CalendarClock className="h-3.5 w-3.5" />
        )}
        Advance day
      </Button>
      <span className="text-warning/70">
        Inject signal — wired in Wave 2 (student + signal picker)
      </span>
      <span className="ml-auto rounded bg-warning/15 px-1.5 py-0.5 font-mono text-[10px] uppercase tracking-wide">
        hidden unless NEXT_PUBLIC_DEMO_TOOLS=true
      </span>
    </div>
  );
}
