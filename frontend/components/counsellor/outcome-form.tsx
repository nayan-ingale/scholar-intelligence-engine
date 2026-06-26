"use client";

/**
 * OutcomeForm — capture what happened, feed the learning loop.
 * =============================================================================
 * The counsellor logs an outcome after acting (LLD §14): pick an OutcomeType,
 * add an optional note, submit. Uses `useRecordOutcome(studentId)` AS-IS — its
 * onSuccess invalidates the student + brief + manager queries so the decision
 * re-scores for free. Previously-recorded outcomes are listed below.
 *
 * The type picker uses native <button>s (keyboard + focus handled natively).
 */

import * as React from "react";
import { Check, History, Send } from "lucide-react";
import { toast } from "sonner";

import { cn } from "@/lib/utils";
import {
  Card,
  CardContent,
  CardHeader,
  CardTitle,
} from "@/components/ui/card";
import { Button } from "@/components/ui/button";
import { useRecordOutcome } from "@/lib/queries";
import type { Outcome, OutcomeType } from "@/lib/types";

import { OUTCOME_ORDER, outcomeStyle, relativeTime, absoluteTime } from "./format";

export interface OutcomeFormProps {
  studentId: string;
  previousOutcomes: Outcome[];
  className?: string;
}

export function OutcomeForm({
  studentId,
  previousOutcomes,
  className,
}: OutcomeFormProps) {
  const [selected, setSelected] = React.useState<OutcomeType | null>(null);
  const [note, setNote] = React.useState("");

  const recordOutcome = useRecordOutcome(studentId, {
    onSuccess: () => {
      toast.success("Outcome recorded — readiness will re-score");
      setSelected(null);
      setNote("");
    },
    onError: () => {
      toast.error("Couldn't record outcome. Please try again.");
    },
  });

  const handleSubmit = React.useCallback(
    (e: React.FormEvent) => {
      e.preventDefault();
      if (!selected) return;
      recordOutcome.mutate({ type: selected, note: note.trim() || undefined });
    },
    [selected, note, recordOutcome],
  );

  const history = [...(previousOutcomes ?? [])].sort(
    (a, b) => new Date(b.at).getTime() - new Date(a.at).getTime(),
  );

  return (
    <Card className={cn("overflow-hidden", className)}>
      <CardHeader className="border-b border-border bg-muted/30 py-4">
        <CardTitle className="text-base">Record outcome</CardTitle>
        <p className="text-xs text-muted-foreground">
          Logging the result tunes the next decision (learning loop).
        </p>
      </CardHeader>

      <CardContent className="space-y-5 pt-5">
        <form onSubmit={handleSubmit} className="space-y-4">
          {/* Type picker */}
          <fieldset className="space-y-2">
            <legend className="text-xs font-semibold uppercase tracking-wide text-muted-foreground">
              What happened?
            </legend>
            <div className="flex flex-wrap gap-2">
              {OUTCOME_ORDER.map((type) => {
                const style = outcomeStyle(type);
                const Icon = style.icon;
                const isActive = selected === type;
                return (
                  <button
                    key={type}
                    type="button"
                    onClick={() => setSelected(isActive ? null : type)}
                    aria-pressed={isActive}
                    title={style.hint}
                    className={cn(
                      "inline-flex items-center gap-1.5 rounded-full border px-3 py-1.5 text-xs font-medium transition-all",
                      "max-sm:min-h-[44px] max-sm:px-4", // comfortable touch target on mobile
                      "focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring focus-visible:ring-offset-2",
                      isActive
                        ? "border-primary bg-primary text-primary-foreground shadow-soft-sm"
                        : "border-border bg-card text-foreground/80 hover:border-primary/40 hover:bg-accent",
                    )}
                  >
                    {isActive ? (
                      <Check className="h-3.5 w-3.5" />
                    ) : (
                      <Icon className="h-3.5 w-3.5" />
                    )}
                    {style.label}
                  </button>
                );
              })}
            </div>
          </fieldset>

          {/* Note */}
          <div className="space-y-1.5">
            <label
              htmlFor="outcome-note"
              className="text-xs font-semibold uppercase tracking-wide text-muted-foreground"
            >
              Note <span className="font-normal normal-case">(optional)</span>
            </label>
            <textarea
              id="outcome-note"
              value={note}
              onChange={(e) => setNote(e.target.value)}
              rows={3}
              placeholder="What did you discuss? Any next step agreed?"
              className={cn(
                "flex w-full rounded-md border border-input bg-card px-3 py-2 text-sm ring-offset-background transition-shadow",
                "placeholder:text-muted-foreground focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring focus-visible:ring-offset-2",
                "resize-none",
              )}
            />
          </div>

          <Button
            type="submit"
            disabled={!selected || recordOutcome.isPending}
            className="gap-2"
          >
            <Send className="h-4 w-4" />
            {recordOutcome.isPending ? "Recording…" : "Record outcome"}
          </Button>
        </form>

        {/* Previous outcomes */}
        {history.length > 0 && (
          <div className="space-y-2.5 border-t border-border pt-4">
            <p className="flex items-center gap-1.5 text-xs font-semibold uppercase tracking-wide text-muted-foreground">
              <History className="h-3.5 w-3.5" aria-hidden />
              Previous outcomes
            </p>
            <ul className="space-y-2">
              {history.map((o) => {
                const style = outcomeStyle(o.type);
                const Icon = style.icon;
                return (
                  <li
                    key={o.id}
                    className="flex items-start gap-3 rounded-lg border border-border bg-background/50 p-3"
                  >
                    <span className="mt-0.5 flex h-7 w-7 shrink-0 items-center justify-center rounded-full bg-secondary text-secondary-foreground">
                      <Icon className="h-3.5 w-3.5" aria-hidden />
                    </span>
                    <div className="min-w-0 flex-1">
                      <div className="flex items-center justify-between gap-2">
                        <span className="text-sm font-medium text-foreground">
                          {style.label}
                        </span>
                        <span
                          className="shrink-0 text-xs text-muted-foreground"
                          title={absoluteTime(o.at)}
                        >
                          {relativeTime(o.at)}
                        </span>
                      </div>
                      {o.note && (
                        <p className="mt-0.5 text-sm leading-snug text-muted-foreground">
                          {o.note}
                        </p>
                      )}
                    </div>
                  </li>
                );
              })}
            </ul>
          </div>
        )}
      </CardContent>
    </Card>
  );
}
