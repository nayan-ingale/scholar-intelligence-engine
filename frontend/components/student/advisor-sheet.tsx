"use client";

/**
 * AdvisorSheet — the on-demand home for the Leap Advisor (all breakpoints).
 * =============================================================================
 * A floating "Ask Leap Advisor" launcher sits bottom-right:
 *   • Mobile: tapping raises a full-width bottom sheet.
 *   • Desktop: opens a tall panel anchored bottom-right.
 *
 * Idle nudge fires once at 75s if the student hasn't opened the advisor yet.
 */

import * as React from "react";
import * as DialogPrimitive from "@radix-ui/react-dialog";
import { AnimatePresence, motion } from "framer-motion";
import { Sparkles, X } from "lucide-react";

import { cn } from "@/lib/utils";
import { Dialog, DialogPortal, DialogOverlay } from "@/components/ui/dialog";

const NUDGE_DELAY_MS = 75_000;

export interface AdvisorSheetProps {
  advisor: React.ReactNode;
  compareCount?: number;
  isUpdating?: boolean;
  hasSuggestion?: boolean;
}

export function AdvisorSheet({
  advisor,
  compareCount = 0,
  isUpdating = false,
  hasSuggestion = false,
}: AdvisorSheetProps) {
  const [open, setOpen] = React.useState(false);
  const [nudge, setNudge] = React.useState(false);
  const engagedRef = React.useRef(false);

  React.useEffect(() => {
    if (open) { engagedRef.current = true; setNudge(false); }
  }, [open]);

  React.useEffect(() => {
    const t = window.setTimeout(() => {
      if (!engagedRef.current) setNudge(true);
    }, NUDGE_DELAY_MS);
    return () => window.clearTimeout(t);
  }, []);

  const dismissNudge = () => { engagedRef.current = true; setNudge(false); };

  return (
    <Dialog open={open} onOpenChange={setOpen}>
      {/* Floating launcher + idle nudge bubble */}
      <div className="fixed bottom-5 right-4 z-40 flex flex-col items-end gap-3 sm:bottom-6 sm:right-6">
        <AnimatePresence>
          {nudge && !open && (
            <motion.div
              initial={{ opacity: 0, y: 12, scale: 0.95 }}
              animate={{ opacity: 1, y: 0, scale: 1 }}
              exit={{ opacity: 0, y: 8, scale: 0.95 }}
              transition={{ duration: 0.3, ease: [0.22, 1, 0.36, 1] }}
              className="relative w-[15.5rem] overflow-hidden rounded-2xl border border-border bg-card px-4 py-3.5 shadow-soft-lg"
            >
              {/* Dismiss button */}
              <button
                type="button"
                aria-label="Dismiss"
                onClick={dismissNudge}
                className="absolute right-2.5 top-2.5 flex h-6 w-6 items-center justify-center rounded-full text-muted-foreground/70 transition-colors hover:bg-muted hover:text-foreground"
              >
                <X className="h-3.5 w-3.5" />
              </button>

              <button
                type="button"
                onClick={() => setOpen(true)}
                className="flex items-start gap-2.5 pr-4 text-left"
              >
                <span className="mt-0.5 flex h-7 w-7 shrink-0 items-center justify-center rounded-full bg-primary/10 text-primary">
                  <Sparkles className="h-3.5 w-3.5" />
                </span>
                <span className="text-[13px] leading-snug text-foreground">
                  Not sure what fits you best?{" "}
                  <span className="font-semibold text-primary">
                    Ask me anything.
                  </span>
                </span>
              </button>
            </motion.div>
          )}
        </AnimatePresence>

        {/* Main launcher FAB */}
        <DialogPrimitive.Trigger asChild>
          <motion.button
            type="button"
            aria-label="Ask the Leap Advisor"
            animate={nudge && !open ? { rotate: [0, -7, 6, -4, 3, 0] } : { rotate: 0 }}
            transition={{ duration: 0.7, repeat: nudge && !open ? 1 : 0, repeatDelay: 1.1 }}
            className={cn(
              "inline-flex h-14 items-center gap-2.5 rounded-full bg-primary pl-4 pr-5 text-primary-foreground shadow-soft-lg transition-transform active:scale-[0.97]",
              (hasSuggestion || nudge) &&
                "ring-2 ring-primary/25 ring-offset-2 ring-offset-background",
            )}
          >
            <span className="relative flex h-7 w-7 items-center justify-center rounded-full bg-primary-foreground/15">
              <Sparkles className="h-4 w-4" />
              {(isUpdating || nudge) && (
                <span className="absolute -right-0.5 -top-0.5 flex h-2.5 w-2.5">
                  <span className="absolute inline-flex h-full w-full animate-ping rounded-full bg-primary-foreground/80 opacity-75" />
                  <span className="relative inline-flex h-2.5 w-2.5 rounded-full bg-primary-foreground" />
                </span>
              )}
            </span>
            <span className="text-sm font-semibold">Ask Leap Advisor</span>
            {compareCount > 0 && (
              <span className="ml-0.5 inline-flex h-5 min-w-5 items-center justify-center rounded-full bg-primary-foreground/20 px-1.5 text-[11px] font-semibold tabular-nums">
                {compareCount}
              </span>
            )}
          </motion.button>
        </DialogPrimitive.Trigger>
      </div>

      <DialogPortal>
        <DialogOverlay className="md:bg-transparent" />
        <DialogPrimitive.Content
          aria-describedby={undefined}
          className={cn(
            "fixed inset-x-0 bottom-0 z-50 flex h-[88vh] flex-col rounded-t-3xl border-t border-border bg-card shadow-soft-lg",
            "md:inset-x-auto md:bottom-6 md:right-6 md:left-auto md:h-[82vh] md:w-[26rem] md:rounded-3xl md:border",
            "duration-300 data-[state=open]:animate-in data-[state=closed]:animate-out data-[state=closed]:slide-out-to-bottom data-[state=open]:slide-in-from-bottom",
          )}
        >
          <DialogPrimitive.Title className="sr-only">
            Leap Advisor
          </DialogPrimitive.Title>

          {/* Handle bar + close */}
          <div className="relative flex shrink-0 items-center justify-center pt-3 pb-1">
            <span aria-hidden className="h-1 w-8 rounded-full bg-border/80" />
            <DialogPrimitive.Close
              aria-label="Close advisor"
              className="absolute right-3 top-1.5 flex h-8 w-8 items-center justify-center rounded-full text-muted-foreground/70 transition-colors hover:bg-muted hover:text-foreground focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring focus-visible:ring-offset-1"
            >
              <X className="h-4 w-4" />
            </DialogPrimitive.Close>
          </div>

          {/* Content */}
          <div className="relative min-h-0 flex-1 overflow-hidden px-0 pb-[max(env(safe-area-inset-bottom),0.5rem)]">
            <div className="h-full">{advisor}</div>
          </div>
        </DialogPrimitive.Content>
      </DialogPortal>
    </Dialog>
  );
}
