"use client";

/**
 * WhatsAppDraft — the ready-to-send message the engine drafted for the student.
 * A bordered "message bubble" with a one-tap Copy action (clipboard + toast).
 * Display-only: it never sends; the counsellor copies it into WhatsApp.
 */

import * as React from "react";
import { Check, Copy, MessageSquare } from "lucide-react";
import { toast } from "sonner";

import { cn } from "@/lib/utils";
import { Button } from "@/components/ui/button";

export interface WhatsAppDraftProps {
  draft: string;
  className?: string;
}

export function WhatsAppDraft({ draft, className }: WhatsAppDraftProps) {
  const [copied, setCopied] = React.useState(false);

  const handleCopy = React.useCallback(async () => {
    try {
      await navigator.clipboard.writeText(draft);
      setCopied(true);
      toast.success("WhatsApp draft copied");
      window.setTimeout(() => setCopied(false), 2000);
    } catch (err) {
      console.error("Clipboard write failed", err);
      toast.error("Couldn't copy — select and copy manually");
    }
  }, [draft]);

  if (!draft) return null;

  return (
    <div className={cn("space-y-2", className)}>
      <div className="flex items-center justify-between">
        <span className="flex items-center gap-1.5 text-xs font-semibold uppercase tracking-wide text-muted-foreground">
          <MessageSquare className="h-3.5 w-3.5" aria-hidden />
          WhatsApp draft
        </span>
        <Button
          type="button"
          variant="ghost"
          size="sm"
          onClick={handleCopy}
          className="h-7 gap-1.5 px-2 text-xs max-sm:h-11 max-sm:px-3"
        >
          {copied ? (
            <Check className="h-3.5 w-3.5 text-success" />
          ) : (
            <Copy className="h-3.5 w-3.5" />
          )}
          {copied ? "Copied" : "Copy"}
        </Button>
      </div>
      <blockquote className="rounded-lg rounded-tl-sm border border-border bg-accent/40 px-4 py-3 text-sm leading-relaxed text-foreground/90">
        {draft}
      </blockquote>
    </div>
  );
}
