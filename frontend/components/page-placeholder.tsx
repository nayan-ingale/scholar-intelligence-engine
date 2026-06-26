"use client";

/**
 * PagePlaceholder — the premium "coming in Wave 2" shell.
 * =============================================================================
 * Wave-1 ships styled, navigable shells for every route so the app builds and
 * the nav works end-to-end. Each placeholder states what the page WILL be and
 * lists the components a Wave-2 agent will drop into the matching
 * components/{student,counsellor,manager}/ folder.
 *
 * Wave-2 agents replace the page body wholesale; this component is not a
 * dependency of the real features.
 */

import * as React from "react";
import {
  CalendarCheck,
  ClipboardList,
  Compass,
  Construction,
  LayoutGrid,
  TrendingUp,
  UserSearch,
  type LucideIcon,
} from "lucide-react";

import { cn } from "@/lib/utils";
import { Badge } from "@/components/ui/badge";
import { Card, CardContent } from "@/components/ui/card";
import { Skeleton } from "@/components/ui/skeleton";
import { FadeIn, PageTransition, Stagger, StaggerItem } from "@/components/motion";

/**
 * Icon registry — pages pass an icon NAME (a string), not a component. This
 * keeps the server-page → client-component boundary serialisable (Next.js
 * forbids passing function/component props across it during static gen).
 */
const ICONS = {
  explore: Compass,
  booking: CalendarCheck,
  brief: ClipboardList,
  student: UserSearch,
  manager: TrendingUp,
  workspace: LayoutGrid,
} satisfies Record<string, LucideIcon>;

export type PlaceholderIcon = keyof typeof ICONS;

export interface PagePlaceholderProps {
  eyebrow: string;
  title: string;
  description: string;
  icon: PlaceholderIcon;
  /** Components/sections this page will host in Wave 2. */
  components: { name: string; note: string }[];
  /** Optional skeleton hint: rows of faux content under the intro. */
  preview?: "grid" | "list" | "split" | "none";
  className?: string;
}

export function PagePlaceholder({
  eyebrow,
  title,
  description,
  icon,
  components,
  preview = "list",
  className,
}: PagePlaceholderProps) {
  const Icon = ICONS[icon];
  return (
    <PageTransition className={cn("px-4 py-8 sm:px-6 lg:py-12", className)}>
      <FadeIn>
        <div className="flex items-start gap-4">
          <span className="flex h-12 w-12 shrink-0 items-center justify-center rounded-xl bg-primary/10 text-primary">
            <Icon className="h-6 w-6" />
          </span>
          <div className="flex-1">
            <div className="flex flex-wrap items-center gap-3">
              <p className="text-xs font-semibold uppercase tracking-[0.16em] text-muted-foreground">
                {eyebrow}
              </p>
              <Badge
                variant="warning"
                className="gap-1 rounded-full text-[10px]"
              >
                <Construction className="h-3 w-3" />
                Coming in Wave 2
              </Badge>
            </div>
            <h1 className="mt-2 text-3xl font-semibold tracking-tight text-foreground">
              {title}
            </h1>
            <p className="mt-2 max-w-2xl text-[15px] leading-relaxed text-muted-foreground">
              {description}
            </p>
          </div>
        </div>
      </FadeIn>

      {/* Components-to-come list */}
      <FadeIn delay={0.08} className="mt-8">
        <Card className="overflow-hidden">
          <CardContent className="p-0">
            <p className="border-b border-border bg-muted/40 px-5 py-3 text-xs font-semibold uppercase tracking-wide text-muted-foreground">
              Wave 2 will assemble
            </p>
            <Stagger className="divide-y divide-border">
              {components.map((c) => (
                <StaggerItem
                  key={c.name}
                  className="flex items-center gap-3 px-5 py-3.5"
                >
                  <span className="h-1.5 w-1.5 shrink-0 rounded-full bg-primary/50" />
                  <code className="rounded bg-secondary px-1.5 py-0.5 font-mono text-[13px] font-medium text-secondary-foreground">
                    {c.name}
                  </code>
                  <span className="text-sm text-muted-foreground">{c.note}</span>
                </StaggerItem>
              ))}
            </Stagger>
          </CardContent>
        </Card>
      </FadeIn>

      {preview !== "none" && (
        <FadeIn delay={0.16} className="mt-6">
          <PreviewSkeleton variant={preview} />
        </FadeIn>
      )}
    </PageTransition>
  );
}

function PreviewSkeleton({ variant }: { variant: "grid" | "list" | "split" }) {
  if (variant === "grid") {
    return (
      <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
        {Array.from({ length: 6 }).map((_, i) => (
          <Card key={i} className="p-5">
            <Skeleton className="h-24 w-full rounded-lg" />
            <Skeleton className="mt-4 h-4 w-3/4" />
            <Skeleton className="mt-2 h-3 w-1/2" />
            <div className="mt-4 flex gap-2">
              <Skeleton className="h-8 w-20 rounded-md" />
              <Skeleton className="h-8 w-20 rounded-md" />
            </div>
          </Card>
        ))}
      </div>
    );
  }

  if (variant === "split") {
    return (
      <div className="grid gap-4 lg:grid-cols-[1.4fr_1fr]">
        <Card className="p-6">
          <Skeleton className="h-5 w-40" />
          <Skeleton className="mt-4 h-40 w-full rounded-lg" />
          <Skeleton className="mt-4 h-3 w-full" />
          <Skeleton className="mt-2 h-3 w-5/6" />
        </Card>
        <Card className="p-6">
          <Skeleton className="h-5 w-32" />
          <div className="mt-4 space-y-3">
            {Array.from({ length: 4 }).map((_, i) => (
              <Skeleton key={i} className="h-12 w-full rounded-lg" />
            ))}
          </div>
        </Card>
      </div>
    );
  }

  return (
    <div className="space-y-3">
      {Array.from({ length: 4 }).map((_, i) => (
        <Card key={i} className="flex items-center gap-4 p-4">
          <Skeleton className="h-12 w-12 rounded-full" />
          <div className="flex-1">
            <Skeleton className="h-4 w-1/3" />
            <Skeleton className="mt-2 h-3 w-1/2" />
          </div>
          <Skeleton className="h-9 w-24 rounded-md" />
        </Card>
      ))}
    </div>
  );
}
