"use client";

/**
 * ChatBubble + TypingIndicator — the visual atoms of the Leap Advisor thread.
 * =============================================================================
 *  • <ChatBubble> renders one USER or ASSISTANT turn. Assistant rows carry the
 *    "Leap Advisor" avatar + name; user rows align right with a teal bubble.
 *  • <TypingIndicator> is the three-dot "advisor is thinking" row shown while a
 *    turn is in flight (LLD §18: typing indicator, no token streaming in v2).
 *
 * Pure presentation — fed `role`/`content`/`at` from a ChatMessage (or an
 * optimistic local row). No data fetching here.
 */

import * as React from "react";
import { Sparkles } from "lucide-react";

import { cn } from "@/lib/utils";
import type { ChatRole } from "@/lib/types";
import { Avatar, AvatarFallback } from "@/components/ui/avatar";
import { formatMessageTime, initialsFromName } from "./student-utils";

export const ADVISOR_NAME = "Leap Advisor";

/** The advisor's identity chip — reused by the bubble + the panel header. */
export function AdvisorAvatar({ className }: { className?: string }) {
  return (
    <Avatar
      className={cn(
        "h-8 w-8 border border-primary/20 bg-primary/10 text-primary",
        className,
      )}
    >
      <AvatarFallback className="bg-primary/10 text-primary">
        <Sparkles className="h-4 w-4" />
      </AvatarFallback>
    </Avatar>
  );
}

export interface ChatBubbleProps {
  role: ChatRole;
  content: string;
  at?: string;
  /** Student initials for the user-side avatar (optional). */
  userName?: string | null;
  /** Dim slightly while an optimistic row awaits its server echo. */
  pending?: boolean;
}

export function ChatBubble({
  role,
  content,
  at,
  userName,
  pending = false,
}: ChatBubbleProps) {
  const isUser = role === "USER";
  const time = formatMessageTime(at);

  return (
    <div
      className={cn(
        "flex w-full items-end gap-2.5",
        isUser ? "justify-end" : "justify-start",
        pending && "opacity-70",
      )}
    >
      {!isUser && <AdvisorAvatar className="mb-0.5" />}

      <div
        className={cn(
          "flex max-w-[80%] flex-col gap-1",
          isUser ? "items-end" : "items-start",
        )}
      >
        {!isUser && (
          <span className="px-1 text-[11px] font-semibold tracking-wide text-muted-foreground">
            {ADVISOR_NAME}
          </span>
        )}
        <div
          className={cn(
            "whitespace-pre-wrap break-words rounded-2xl px-3.5 py-2.5 text-sm leading-relaxed shadow-soft-sm",
            isUser
              ? "rounded-br-md bg-primary text-primary-foreground"
              : "rounded-bl-md border border-border bg-card text-foreground",
          )}
        >
          {content}
        </div>
        {time && (
          <span className="px-1 text-[10px] tabular-nums text-muted-foreground/70">
            {time}
          </span>
        )}
      </div>

      {isUser && (
        <Avatar className="mb-0.5 h-8 w-8 border border-border">
          <AvatarFallback className="bg-secondary text-[11px] text-secondary-foreground">
            {initialsFromName(userName)}
          </AvatarFallback>
        </Avatar>
      )}
    </div>
  );
}

/** Animated three-dot "advisor is composing a reply" indicator. */
export function TypingIndicator() {
  return (
    <div className="flex w-full items-end gap-2.5" aria-live="polite">
      <AdvisorAvatar className="mb-0.5" />
      <div className="flex flex-col gap-1">
        <span className="px-1 text-[11px] font-semibold tracking-wide text-muted-foreground">
          {ADVISOR_NAME}
        </span>
        <div className="flex items-center gap-1.5 rounded-2xl rounded-bl-md border border-border bg-card px-4 py-3 shadow-soft-sm">
          <span className="sr-only">Advisor is typing</span>
          {[0, 1, 2].map((i) => (
            <span
              key={i}
              className="h-1.5 w-1.5 animate-bounce rounded-full bg-primary/60"
              style={{ animationDelay: `${i * 0.15}s`, animationDuration: "1s" }}
            />
          ))}
        </div>
      </div>
    </div>
  );
}
