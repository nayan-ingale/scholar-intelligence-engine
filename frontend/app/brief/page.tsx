"use client";

/**
 * /brief — the Daily Action Brief (COUNSELLOR home · LLD §16).
 * =============================================================================
 * The counsellor's morning queue: a greeting + yesterday's interaction /
 * flagged headline, then a ranked queue of flagged students each with a
 * compact readiness gauge, primary blocker, recommended channel, one-line NBA,
 * and a link into the student's Decision Intelligence view.
 *
 * All logic + UI live in <BriefView> (components/counsellor) — it consumes
 * useBrief() from lib and owns its loading / empty / error states.
 */

import { BriefView } from "@/components/counsellor";

export default function BriefPage() {
  return <BriefView />;
}
