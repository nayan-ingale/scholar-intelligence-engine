"use client";

/**
 * /booking — the hand-off (LLD §3.2 / §16/§23).
 * =============================================================================
 * The emotional pivot of the demo. The student picks a counselling slot →
 * useBook() (POST /booking → {appointment, decision, aiBrief}). On success we
 * swap the picker for a premium HandoffConfirmation that emphasises the
 * hand-off: "Your counsellor is being briefed by AI…".
 *
 * useBook already invalidates the student/brief/ai-brief queries so the
 * counsellor side is armed the instant we switch roles. Graceful loading +
 * error states; no demo data, no dev controls.
 */

import * as React from "react";
import { useRouter } from "next/navigation";
import { AnimatePresence, motion } from "framer-motion";
import { AlertCircle, ArrowLeft, CalendarCheck, ShieldCheck, Sparkles } from "lucide-react";
import { toast } from "sonner";

import { useBook } from "@/lib/queries";
import type { BookingResponse } from "@/lib/types";
import { Card } from "@/components/ui/card";
import { FadeIn, PageTransition } from "@/components/motion";
import { HandoffConfirmation, SlotPicker, type Slot } from "@/components/student";

const MOTION_EASE = [0.22, 1, 0.36, 1] as const;

export default function BookingPage() {
  const router = useRouter();
  const [confirmed, setConfirmed] = React.useState<BookingResponse | null>(null);

  const book = useBook({
    onSuccess: (data) => setConfirmed(data),
    onError: (err) =>
      toast.error("Booking failed", {
        description:
          err.message ||
          "We couldn't confirm your slot. Please try again in a moment.",
      }),
  });

  const handleBook = React.useCallback(
    (slot: Slot, type: string) => {
      book.mutate({ slot: slot.iso, type });
    },
    [book],
  );

  return (
    <PageTransition className="px-4 py-8 sm:px-6 lg:py-12">
      <AnimatePresence mode="wait">
        {confirmed ? (
          <motion.div
            key="confirmation"
            initial={{ opacity: 0, y: 12 }}
            animate={{ opacity: 1, y: 0 }}
            transition={{ duration: 0.45, ease: MOTION_EASE }}
          >
            <HandoffConfirmation
              booking={confirmed}
              onBackToExplore={() => router.push("/explore")}
            />
          </motion.div>
        ) : (
          <motion.div
            key="picker"
            initial={{ opacity: 0 }}
            animate={{ opacity: 1 }}
            exit={{ opacity: 0, y: -8 }}
            transition={{ duration: 0.3, ease: MOTION_EASE }}
            className="mx-auto max-w-2xl"
          >
            {/* Header */}
            <FadeIn>
              <button
                type="button"
                onClick={() => router.push("/explore")}
                className="mb-4 inline-flex items-center gap-1.5 text-sm font-medium text-muted-foreground transition-colors hover:text-foreground"
              >
                <ArrowLeft className="h-4 w-4" />
                Back to explore
              </button>
              <div className="flex items-start gap-3">
                <span className="flex h-11 w-11 shrink-0 items-center justify-center rounded-xl bg-primary/10 text-primary">
                  <CalendarCheck className="h-6 w-6" />
                </span>
                <div>
                  <h1 className="font-display text-2xl font-semibold tracking-tight text-foreground">
                    Book a counsellor
                  </h1>
                  <p className="mt-1 max-w-xl text-sm text-muted-foreground">
                    Pick a time that works for you. The moment you book, your
                    counsellor is briefed by AI on everything you&rsquo;ve
                    explored — so the conversation starts where you left off.
                  </p>
                </div>
              </div>
            </FadeIn>

            {/* "What happens when you book" reassurance */}
            <FadeIn delay={0.08} className="mt-6">
              <Card className="flex items-center gap-3 border-primary/20 bg-brand-wash p-4">
                <Sparkles className="h-5 w-5 shrink-0 text-primary" />
                <p className="text-sm leading-relaxed text-foreground">
                  Booking instantly prepares an{" "}
                  <span className="font-semibold">AI brief</span> and a fresh
                  readiness read for your counsellor. No repeating yourself.
                </p>
              </Card>
            </FadeIn>

            {/* Picker */}
            <FadeIn delay={0.14} className="mt-6">
              <Card className="p-6">
                <SlotPicker onBook={handleBook} isBooking={book.isPending} />
              </Card>
            </FadeIn>

            {book.isError && (
              <FadeIn className="mt-4">
                <Card className="flex items-center gap-3 border-destructive/30 bg-destructive/5 p-4">
                  <AlertCircle className="h-5 w-5 shrink-0 text-destructive" />
                  <p className="text-sm text-foreground">
                    We couldn&rsquo;t confirm your booking. Please pick a slot
                    and try again.
                  </p>
                </Card>
              </FadeIn>
            )}

            <FadeIn delay={0.2} className="mt-5">
              <p className="flex items-center justify-center gap-1.5 text-center text-xs text-muted-foreground">
                <ShieldCheck className="h-3.5 w-3.5" />
                Free 30-minute session · No commitment
              </p>
            </FadeIn>
          </motion.div>
        )}
      </AnimatePresence>
    </PageTransition>
  );
}
