"use client";

/**
 * OpportunitiesPanel — rich product / next-step opportunities.
 * =============================================================================
 * Surfaces actionable guidance — not advertising. Each opportunity shows:
 *   • What is missing / needed (type chip)
 *   • Specific reason for this student
 *   • Expected impact
 *   • Recommended product / action
 *
 * Also lists concrete follow-up needs derived from the flagged queue.
 */

import * as React from "react";
import {
  CreditCard,
  ExternalLink,
  FileText,
  GraduationCap,
  Languages,
  Lightbulb,
  MessageCircleWarning,
  Sparkles,
  TrendingUp,
  type LucideIcon,
} from "lucide-react";

import { cn } from "@/lib/utils";
import { Stagger, StaggerItem } from "@/components/motion";
import type {
  BlockerType,
  DecisionSummary,
  ProductOpportunity,
} from "@/lib/types";
import {
  EmptyHint,
  PanelCard,
  PanelHeading,
} from "@/components/manager/manager-shared";
import { blockerStyle } from "./format";

/* -------------------------------------------------------------------------- */
/* Opportunity icon                                                            */
/* -------------------------------------------------------------------------- */

function opportunityIcon(type: string): LucideIcon {
  const t = (type || "").toLowerCase();
  if (/(ielts|pte|det|english|language)/.test(t)) return Languages;
  if (/(loan|finance|scholarship|fund)/.test(t)) return CreditCard;
  if (/(sop|lor|document|transcript)/.test(t)) return FileText;
  if (/(course|university|program|admission)/.test(t)) return GraduationCap;
  return Lightbulb;
}

/** Expected impact line keyed off opportunity type keywords. */
function expectedImpact(type: string, title: string): string {
  const t = (type || "").toLowerCase();
  const ti = (title || "").toLowerCase();
  if (/(ielts|pte|det|english|language)/.test(t) || /(ielts|pte|det)/.test(ti)) {
    return "Eligible for ~80% of shortlisted universities";
  }
  if (/(loan|finance)/.test(t)) {
    return "Removes the financial blocker — direct path to conversion";
  }
  if (/(scholarship|fund)/.test(t)) {
    return "Reduces effective cost — increases affordability fit";
  }
  if (/(sop|document)/.test(t)) {
    return "Unblocks application submission — next stage ready";
  }
  if (/(course|university)/.test(t)) {
    return "Improves shortlist quality and admit probability";
  }
  return "Directly addresses the student's primary blocker";
}

/* -------------------------------------------------------------------------- */
/* Queue needs                                                                 */
/* -------------------------------------------------------------------------- */

interface QueueNeed {
  studentId: string;
  studentName: string;
  blocker: BlockerType;
  label: string;
  icon: LucideIcon;
}

function needFromBlocker(item: DecisionSummary): QueueNeed | null {
  switch (item.primaryBlocker) {
    case "FINANCIAL":
      return { studentId: item.studentId, studentName: item.studentName, blocker: item.primaryBlocker, label: "Loan / scholarship conversation", icon: CreditCard };
    case "DOCUMENTS":
      return { studentId: item.studentId, studentName: item.studentName, blocker: item.primaryBlocker, label: "Documents follow-up (SOP / transcripts)", icon: FileText };
    case "DISENGAGEMENT":
      return { studentId: item.studentId, studentName: item.studentName, blocker: item.primaryBlocker, label: "Re-engage before they go cold", icon: MessageCircleWarning };
    default:
      return null;
  }
}

/* -------------------------------------------------------------------------- */
/* Component                                                                  */
/* -------------------------------------------------------------------------- */

export interface OpportunitiesPanelProps {
  opportunities?: ProductOpportunity[];
  queue?: DecisionSummary[];
  className?: string;
}

export function OpportunitiesPanel({ opportunities, queue, className }: OpportunitiesPanelProps) {
  const opps = (opportunities ?? []).filter((o) => o?.title?.trim());
  // The "Needs follow-up" list is roster-derived; only show it when a queue is
  // supplied (the Workspace). On a single-student detail page (no queue) it's
  // omitted so the panel stays focused on that student's product opportunities.
  const showNeeds = queue !== undefined;
  const needs = (queue ?? []).map(needFromBlocker).filter((n): n is QueueNeed => n != null);

  return (
    <div className={cn("flex flex-col gap-6", className)}>
      {/* Product opportunities */}
      <PanelCard>
        <PanelHeading
          icon={<Sparkles className="h-4 w-4" />}
          title="Product opportunities"
          subtitle="Where a Leap product is the unlock — surfaced from conversations"
        />
        {opps.length === 0 ? (
          <EmptyHint icon={<Sparkles className="h-6 w-6" />}>
            No product opportunities surfaced yet. They appear as the advisor
            learns what each student needs.
          </EmptyHint>
        ) : (
          <Stagger className="flex flex-col gap-3 p-4 sm:p-5">
            {opps.map((opp, i) => {
              const Icon = opportunityIcon(opp.type);
              const impact = expectedImpact(opp.type, opp.title);
              const href = opp.productUrl?.trim();
              const external = href ? /^https?:\/\//i.test(href) : false;

              return (
                <StaggerItem key={`${opp.title}-${i}`}>
                  <div className="overflow-hidden rounded-xl border border-border bg-card shadow-soft-sm">
                    {/* Header row */}
                    <div className="flex items-start gap-3 border-b border-border/60 bg-muted/30 px-4 py-3">
                      <span className="mt-0.5 flex h-8 w-8 shrink-0 items-center justify-center rounded-lg bg-primary/10 text-primary">
                        <Icon className="h-4 w-4" aria-hidden />
                      </span>
                      <div className="min-w-0 flex-1">
                        <div className="flex items-center gap-2">
                          <p className="text-sm font-semibold text-foreground">
                            {opp.title}
                          </p>
                          {opp.relevance?.trim() && (
                            <span className="shrink-0 rounded-full bg-primary/10 px-2 py-0.5 text-[10px] font-medium text-primary">
                              {opp.relevance}
                            </span>
                          )}
                        </div>
                        {opp.type && (
                          <p className="text-[11px] uppercase tracking-wide text-muted-foreground">
                            {opp.type.replace(/_/g, " ")}
                          </p>
                        )}
                      </div>
                    </div>

                    <div className="space-y-2.5 px-4 py-3">
                      {/* Reason */}
                      {opp.reason?.trim() && (
                        <div>
                          <p className="text-[11px] font-semibold uppercase tracking-wide text-muted-foreground">
                            Why this student
                          </p>
                          <p className="mt-0.5 text-xs leading-relaxed text-foreground/80">
                            {opp.reason}
                          </p>
                        </div>
                      )}

                      {/* Expected impact */}
                      <div className="flex items-start gap-2 rounded-md bg-success/[0.06] px-3 py-2">
                        <TrendingUp className="mt-0.5 h-3.5 w-3.5 shrink-0 text-success/70" />
                        <div>
                          <p className="text-[11px] font-semibold uppercase tracking-wide text-success/70">
                            Expected impact
                          </p>
                          <p className="text-xs font-medium leading-snug text-foreground">
                            {impact}
                          </p>
                        </div>
                      </div>

                      {/* CTA link */}
                      {href && (
                        <a
                          href={href}
                          {...(external ? { target: "_blank", rel: "noopener noreferrer" } : {})}
                          className="flex items-center gap-1.5 text-xs font-medium text-primary hover:underline"
                        >
                          Recommend product
                          {external && <ExternalLink className="h-3 w-3" />}
                        </a>
                      )}
                    </div>
                  </div>
                </StaggerItem>
              );
            })}
          </Stagger>
        )}
      </PanelCard>

      {/* Needs follow-up — roster-derived; Workspace only (queue supplied) */}
      {showNeeds && (
      <PanelCard>
        <PanelHeading
          icon={<GraduationCap className="h-4 w-4" />}
          title="Needs follow-up"
          subtitle="Concrete next steps read from today's flagged students"
        />
        {needs.length === 0 ? (
          <EmptyHint icon={<GraduationCap className="h-6 w-6" />}>
            No follow-up needs in today&rsquo;s queue — nothing waiting on a
            next step.
          </EmptyHint>
        ) : (
          <Stagger className="divide-y divide-border">
            {needs.map((need) => {
              const NeedIcon = need.icon;
              const style = blockerStyle(need.blocker);
              return (
                <StaggerItem key={`${need.studentId}-${need.label}`}>
                  <div className="flex items-center gap-3 px-5 py-3 sm:px-6">
                    <span className="flex h-8 w-8 shrink-0 items-center justify-center rounded-lg bg-warning/10 text-warning">
                      <NeedIcon className="h-4 w-4" aria-hidden />
                    </span>
                    <div className="min-w-0 flex-1">
                      <p className="truncate text-sm font-medium text-foreground">
                        {need.studentName}
                      </p>
                      <p className="truncate text-xs text-muted-foreground">
                        {need.label}
                      </p>
                    </div>
                    <span className="shrink-0 rounded-full bg-secondary px-2 py-0.5 text-[11px] font-medium text-secondary-foreground">
                      {style.label}
                    </span>
                  </div>
                </StaggerItem>
              );
            })}
          </Stagger>
        )}
      </PanelCard>
      )}
    </div>
  );
}
