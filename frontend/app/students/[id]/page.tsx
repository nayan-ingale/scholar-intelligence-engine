"use client";

/**
 * /students/[id] — Decision Intelligence + AI Brief (COUNSELLOR · LLD §16).
 * =============================================================================
 * The counsellor's working view of one student: profile + funnel journey +
 * activity timeline on the left; Decision Intelligence (readiness gauge with
 * the explainable contribution breakdown, blocker, owner/channel, talking
 * points, NBA, WhatsApp draft, reasoning, confidence), the AI Brief hand-off,
 * and outcome capture on the right.
 *
 * All logic + UI live in <StudentDetailView> (components/counsellor) — it
 * consumes useStudent()/useAiBrief()/useRecordOutcome() from lib and owns its
 * loading / empty / error states.
 */

import { StudentDetailView } from "@/components/counsellor";

export default function StudentDetailPage({
  params,
}: {
  params: { id: string };
}) {
  return <StudentDetailView studentId={params.id} />;
}
