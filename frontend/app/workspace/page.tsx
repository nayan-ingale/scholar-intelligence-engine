"use client";

/**
 * /workspace — the Counsellor Workspace (COUNSELLOR · LLD §16).
 * =============================================================================
 * The single operational hub: Today's Priority Queue · AI Brief · Student
 * Detail · Insights (the merged Manager opportunity view) · Opportunities ·
 * Learning Loop, behind tabs. All logic + UI live in <CounsellorWorkspace>
 * (components/counsellor) — it consumes useBrief()/useStudent() and owns its
 * loading / empty / error states.
 *
 * Wrapped in Suspense because the workspace reads the `?tab=` search param
 * (Next 14 requires a Suspense boundary around useSearchParams()).
 */

import * as React from "react";
import { Loader2 } from "lucide-react";

import { CounsellorWorkspace } from "@/components/counsellor";

export default function WorkspacePage() {
  return (
    <React.Suspense fallback={<WorkspaceFallback />}>
      <CounsellorWorkspace />
    </React.Suspense>
  );
}

function WorkspaceFallback() {
  return (
    <div className="flex min-h-[60vh] items-center justify-center">
      <Loader2 className="h-6 w-6 animate-spin text-primary" aria-hidden />
    </div>
  );
}
