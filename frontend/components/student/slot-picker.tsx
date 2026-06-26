"use client";

/**
 * SlotPicker — choose a counselling slot + session type, then book.
 * =============================================================================
 * The slots are UI affordances generated relative to "now" (the next few
 * working days × a couple of times) — NOT seeded backend data. The chosen slot
 * is sent as an ISO instant in `BookingRequest{ slot, type }` via useBook (the
 * page owns the mutation so it can show the hand-off confirmation on success).
 */

import * as React from "react";
import { CalendarCheck, Clock, Loader2, Video } from "lucide-react";

import { cn } from "@/lib/utils";
import { Button } from "@/components/ui/button";

/** A bookable slot the student can pick. */
export interface Slot {
  /** ISO instant sent to the API. */
  iso: string;
  dayLabel: string;
  timeLabel: string;
}

const SESSION_TYPES = [
  { value: "VIDEO_CALL", label: "Video call", icon: Video },
  { value: "PHONE_CALL", label: "Phone call", icon: Clock },
] as const;

/** Build the next `days` weekdays, each at the given hours, from `from`. */
function buildSlots(from: Date, days: number, hours: number[]): Slot[] {
  const slots: Slot[] = [];
  const cursor = new Date(from);
  cursor.setHours(0, 0, 0, 0);
  let added = 0;
  // Start from tomorrow.
  cursor.setDate(cursor.getDate() + 1);

  while (added < days) {
    const dow = cursor.getDay();
    if (dow !== 0 && dow !== 6) {
      for (const h of hours) {
        const slot = new Date(cursor);
        slot.setHours(h, 0, 0, 0);
        slots.push({
          iso: slot.toISOString(),
          dayLabel: slot.toLocaleDateString("en-US", {
            weekday: "short",
            month: "short",
            day: "numeric",
          }),
          timeLabel: slot.toLocaleTimeString("en-US", {
            hour: "numeric",
            minute: "2-digit",
          }),
        });
      }
      added += 1;
    }
    cursor.setDate(cursor.getDate() + 1);
  }
  return slots;
}

export interface SlotPickerProps {
  onBook: (slot: Slot, type: string) => void;
  isBooking?: boolean;
  className?: string;
}

export function SlotPicker({ onBook, isBooking = false, className }: SlotPickerProps) {
  // Compute slots once on mount so they stay stable across re-renders.
  const slots = React.useMemo(() => buildSlots(new Date(), 3, [11, 16]), []);

  const [selected, setSelected] = React.useState<string | null>(null);
  const [type, setType] = React.useState<string>(SESSION_TYPES[0].value);

  const chosen = slots.find((s) => s.iso === selected) ?? null;

  // Group slots by day for a tidy two-column-ish layout.
  const byDay = React.useMemo(() => {
    const map = new Map<string, Slot[]>();
    for (const s of slots) {
      const list = map.get(s.dayLabel) ?? [];
      list.push(s);
      map.set(s.dayLabel, list);
    }
    return Array.from(map.entries());
  }, [slots]);

  return (
    <div className={cn("space-y-6", className)}>
      {/* Session type */}
      <div>
        <p className="mb-2 text-xs font-medium uppercase tracking-wide text-muted-foreground">
          Session type
        </p>
        <div className="grid grid-cols-2 gap-2 sm:flex">
          {SESSION_TYPES.map((opt) => {
            const Icon = opt.icon;
            const active = type === opt.value;
            return (
              <button
                key={opt.value}
                type="button"
                onClick={() => setType(opt.value)}
                aria-pressed={active}
                className={cn(
                  "inline-flex h-11 items-center justify-center gap-2 rounded-lg border px-3.5 text-sm font-medium transition-colors sm:justify-start",
                  active
                    ? "border-primary bg-primary/10 text-primary"
                    : "border-border bg-card text-muted-foreground hover:bg-accent/60 hover:text-foreground",
                )}
              >
                <Icon className="h-4 w-4" />
                {opt.label}
              </button>
            );
          })}
        </div>
      </div>

      {/* Slots */}
      <div>
        <p className="mb-2 text-xs font-medium uppercase tracking-wide text-muted-foreground">
          Pick a time
        </p>
        <div className="space-y-3">
          {byDay.map(([day, daySlots]) => (
            <div key={day} className="flex flex-col gap-2 sm:flex-row sm:items-center">
              <span className="shrink-0 text-sm font-medium text-foreground sm:w-32">
                {day}
              </span>
              <div className="flex flex-wrap gap-2">
                {daySlots.map((slot) => {
                  const active = slot.iso === selected;
                  return (
                    <button
                      key={slot.iso}
                      type="button"
                      onClick={() => setSelected(slot.iso)}
                      aria-pressed={active}
                      className={cn(
                        "inline-flex h-11 items-center gap-1.5 rounded-lg border px-4 text-sm tabular-nums transition-colors",
                        active
                          ? "border-primary bg-primary text-primary-foreground shadow-soft-sm"
                          : "border-border bg-card text-foreground hover:border-primary/50 hover:bg-accent/60",
                      )}
                    >
                      <Clock className="h-3.5 w-3.5 opacity-70" />
                      {slot.timeLabel}
                    </button>
                  );
                })}
              </div>
            </div>
          ))}
        </div>
      </div>

      <Button
        size="lg"
        className="w-full gap-2"
        disabled={!chosen || isBooking}
        onClick={() => chosen && onBook(chosen, type)}
      >
        {isBooking ? (
          <>
            <Loader2 className="h-4 w-4 animate-spin" />
            Booking & briefing your counsellor…
          </>
        ) : (
          <>
            <CalendarCheck className="h-4 w-4" />
            {chosen
              ? `Confirm ${chosen.dayLabel}, ${chosen.timeLabel}`
              : "Select a slot to book"}
          </>
        )}
      </Button>
    </div>
  );
}
