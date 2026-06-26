"use client";

/**
 * AdvisorPanel — the persistent Leap Advisor (Study Abroad Advisor; Explore hub).
 * =============================================================================
 * ONE continuous conversation (LLD §3.1 / §18):
 *   • history    ← useConversation()            (the single persistent thread)
 *   • send turn  → useSendMessage()             (optimistic USER bubble + typing
 *                  indicator while the reply is in flight, then the reply +
 *                  conditionally a BookCounsellorCTA per recommendationStrength)
 *
 * Premium chat affordances: Leap Advisor avatar/name, message bubbles, a
 * three-dot typing indicator, smooth auto-scroll to the newest turn.
 */

import * as React from "react";
import { AnimatePresence, motion } from "framer-motion";
import { AlertCircle, ArrowUp, Sparkles, WifiOff } from "lucide-react";

import { cn } from "@/lib/utils";
import { useAuth } from "@/lib/auth";
import { useConversation, useSendMessage } from "@/lib/queries";
import type {
  ProductOpportunity,
  RecommendationStrength,
} from "@/lib/types";
import { Skeleton } from "@/components/ui/skeleton";
import {
  ADVISOR_NAME,
  AdvisorAvatar,
  ChatBubble,
  TypingIndicator,
} from "./chat-bubble";
import { BookCounsellorCTA } from "./book-counsellor-cta";
import { readSignals, readOpportunity, type AdvisorSignals } from "./signals";

interface PendingTurn {
  id: string;
  text: string;
  at: string;
}

const SUGGESTED_PROMPTS = [
  "Which of these is better for ROI?",
  "Do I qualify for scholarships?",
  "How are the placements?",
] as const;

export interface AdvisorPanelProps {
  onAfterTurn?: () => void;
  onSignals?: (signals: AdvisorSignals) => void;
  onOpportunity?: (opportunity: ProductOpportunity) => void;
  onThinkingChange?: (thinking: boolean) => void;
  onRecommendationChange?: (strength: RecommendationStrength) => void;
  onBook: () => void;
  className?: string;
}

export function AdvisorPanel({
  onAfterTurn,
  onSignals,
  onOpportunity,
  onThinkingChange,
  onRecommendationChange,
  onBook,
  className,
}: AdvisorPanelProps) {
  const { name } = useAuth();
  const conversation = useConversation();
  const conversationId = conversation.data?.conversationId;

  const [draft, setDraft] = React.useState("");
  const [pending, setPending] = React.useState<PendingTurn | null>(null);
  const [latestStrength, setLatestStrength] =
    React.useState<RecommendationStrength>("NONE");

  const scrollRef = React.useRef<HTMLDivElement>(null);

  const sendMessage = useSendMessage({
    onSuccess: (turn) => {
      setLatestStrength(turn.recommendationStrength);
      const signals = readSignals(turn);
      if (signals) onSignals?.(signals);
      const opportunity = readOpportunity(turn);
      if (opportunity) onOpportunity?.(opportunity);
      setPending(null);
      onAfterTurn?.();
    },
    onError: () => {
      setPending(null);
    },
  });

  const messages = conversation.data?.messages ?? [];
  const isThinking = sendMessage.isPending;

  React.useEffect(() => { onThinkingChange?.(isThinking); }, [isThinking, onThinkingChange]);
  React.useEffect(() => { onRecommendationChange?.(latestStrength); }, [latestStrength, onRecommendationChange]);

  React.useEffect(() => {
    const signals = readSignals(conversation.data);
    if (signals) onSignals?.(signals);
    const opportunity = readOpportunity(conversation.data);
    if (opportunity) onOpportunity?.(opportunity);
  }, [conversation.data, onSignals, onOpportunity]);

  React.useEffect(() => {
    const el = scrollRef.current;
    if (!el) return;
    el.scrollTo({ top: el.scrollHeight, behavior: "smooth" });
  }, [messages.length, pending, isThinking, latestStrength]);

  function submit(text: string) {
    const trimmed = text.trim();
    if (!trimmed || !conversationId || isThinking) return;
    setDraft("");
    setLatestStrength("NONE");
    setPending({ id: `pending-${Date.now()}`, text: trimmed, at: new Date().toISOString() });
    sendMessage.mutate({ conversationId, text: trimmed });
  }

  function handleSubmit(e: React.FormEvent) {
    e.preventDefault();
    submit(draft);
  }

  const disabled = !conversationId || isThinking;
  const showEmptyState = !conversation.isLoading && !conversation.isError && messages.length === 0 && !pending;

  return (
    <section
      className={cn("flex h-full flex-col overflow-hidden", className)}
      aria-label="Leap Advisor"
    >
      {/* Header */}
      <header className="flex items-center gap-3 border-b border-border/60 px-4 py-3">
        <AdvisorAvatar className="h-9 w-9" />
        <div className="flex flex-col leading-tight">
          <span className="font-display text-sm font-semibold tracking-tight text-foreground">
            {ADVISOR_NAME}
          </span>
          <span className="flex items-center gap-1.5 text-[11px] text-muted-foreground">
            <span className="h-1.5 w-1.5 rounded-full bg-success" />
            Study Abroad Advisor
          </span>
        </div>
        <Sparkles className="ml-auto h-4 w-4 text-primary/40" />
      </header>

      {/* Thread */}
      <div ref={scrollRef} className="flex-1 space-y-4 overflow-y-auto px-4 py-4">
        {conversation.isLoading && <ThreadSkeleton />}

        {conversation.isError && <ThreadError />}

        {showEmptyState && (
          <AdvisorWelcome name={name} onPick={submit} disabled={disabled} />
        )}

        {messages.map((m) => (
          <ChatBubble
            key={m.id}
            role={m.role}
            content={m.content}
            at={m.at}
            userName={name}
          />
        ))}

        {pending && (
          <ChatBubble role="USER" content={pending.text} at={pending.at} userName={name} pending />
        )}

        {isThinking && <TypingIndicator />}

        <AnimatePresence>
          {!isThinking && latestStrength !== "NONE" && (
            <motion.div
              initial={{ opacity: 0, y: 8 }}
              animate={{ opacity: 1, y: 0 }}
              exit={{ opacity: 0, y: 8 }}
              transition={{ duration: 0.3 }}
            >
              <BookCounsellorCTA strength={latestStrength} onBook={onBook} />
            </motion.div>
          )}
        </AnimatePresence>

        {sendMessage.isError && (
          <p className="ml-10 inline-flex items-center gap-1.5 text-xs text-destructive">
            <AlertCircle className="h-3.5 w-3.5" />
            Your message didn&rsquo;t send. Please try again.
          </p>
        )}
      </div>

      {/* Composer */}
      <form
        onSubmit={handleSubmit}
        className="border-t border-border/60 bg-card/80 px-3 pb-3 pt-2.5 backdrop-blur"
      >
        <div className="flex items-center gap-2 rounded-xl border border-border bg-background/80 px-3 py-1.5 shadow-soft-sm">
          <input
            value={draft}
            onChange={(e) => setDraft(e.target.value)}
            onKeyDown={(e) => {
              if (e.key === "Enter" && !e.shiftKey) {
                e.preventDefault();
                submit(draft);
              }
            }}
            placeholder={
              conversationId
                ? "Ask about ROI, scholarships, placements…"
                : "Connecting to your advisor…"
            }
            disabled={disabled}
            aria-label="Message the advisor"
            className="flex-1 bg-transparent text-sm text-foreground placeholder:text-muted-foreground/60 focus:outline-none disabled:cursor-not-allowed disabled:opacity-50"
          />
          <button
            type="submit"
            disabled={disabled || !draft.trim()}
            aria-label="Send message"
            className="flex h-8 w-8 shrink-0 items-center justify-center rounded-lg bg-primary text-primary-foreground transition-all hover:bg-primary/90 disabled:cursor-not-allowed disabled:opacity-40"
          >
            <ArrowUp className="h-4 w-4" />
          </button>
        </div>
        <p className="mt-2 px-1 text-[10px] leading-snug text-muted-foreground/60">
          {ADVISOR_NAME} answers study-abroad questions and updates your
          recommendations as you chat.
        </p>
      </form>
    </section>
  );
}

/* -------------------------------------------------------------------------- */
/* Sub-views                                                                    */
/* -------------------------------------------------------------------------- */

function AdvisorWelcome({
  name,
  onPick,
  disabled,
}: {
  name: string | null;
  onPick: (text: string) => void;
  disabled: boolean;
}) {
  const first = name?.split(" ")[0] ?? "there";
  return (
    <div className="flex flex-col items-start gap-3 py-2">
      <AdvisorAvatar className="h-10 w-10" />
      <div className="rounded-2xl rounded-bl-md border border-border bg-card px-3.5 py-2.5 text-sm leading-relaxed text-foreground shadow-soft-sm">
        Hi {first} — I&rsquo;m your {ADVISOR_NAME}. Ask me anything about the
        universities you&rsquo;re exploring: fit, fees, ROI, scholarships or
        placements. As we talk, I&rsquo;ll sharpen the list on the left for you.
      </div>
      <div className="flex flex-wrap gap-2 pl-1">
        {SUGGESTED_PROMPTS.map((prompt) => (
          <button
            key={prompt}
            type="button"
            disabled={disabled}
            onClick={() => onPick(prompt)}
            className="rounded-full border border-border bg-secondary/60 px-3 py-1.5 text-xs font-medium text-secondary-foreground transition-colors hover:bg-accent hover:text-accent-foreground disabled:opacity-50"
          >
            {prompt}
          </button>
        ))}
      </div>
    </div>
  );
}

function ThreadSkeleton() {
  return (
    <div className="space-y-4">
      <div className="flex items-end gap-2.5">
        <Skeleton className="h-8 w-8 rounded-full" />
        <Skeleton className="h-14 w-3/5 rounded-2xl" />
      </div>
      <div className="flex items-end justify-end gap-2.5">
        <Skeleton className="h-10 w-2/5 rounded-2xl" />
        <Skeleton className="h-8 w-8 rounded-full" />
      </div>
      <div className="flex items-end gap-2.5">
        <Skeleton className="h-8 w-8 rounded-full" />
        <Skeleton className="h-20 w-3/4 rounded-2xl" />
      </div>
    </div>
  );
}

function ThreadError() {
  return (
    <motion.div
      initial={{ opacity: 0, y: 6 }}
      animate={{ opacity: 1, y: 0 }}
      transition={{ duration: 0.3 }}
      className="flex flex-col items-center gap-3 rounded-2xl bg-muted/50 px-5 py-8 text-center"
    >
      <span className="flex h-11 w-11 items-center justify-center rounded-full bg-card shadow-soft-sm">
        <WifiOff className="h-5 w-5 text-muted-foreground" />
      </span>
      <div>
        <p className="text-sm font-semibold text-foreground">
          Couldn&rsquo;t reach the advisor
        </p>
        <p className="mt-1 max-w-[17rem] text-xs leading-relaxed text-muted-foreground">
          We&rsquo;ll reconnect automatically — try asking a question in a moment.
        </p>
      </div>
    </motion.div>
  );
}
