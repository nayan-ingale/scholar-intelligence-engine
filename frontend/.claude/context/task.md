# Task — Counsellor-experience redesign (frontend only)

## Lane
Feature (multi-file redesign, new component + new helper, no new API).

## Project profile
`next+tailwind+shadcn` (NOT scholar-ui, NOT RTK). React Query for server state, framer-motion
for animation, lucide for icons, CSS-variable design tokens (teal palette) in app/globals.css.
Scholar-ui-specific guardrails (sx props, scholar-ui spacing tokens) DO NOT apply. Universal
guardrails apply: token colours not raw hex, accessible interactive elements, stable keys,
no console.log, no unjustified `any`, named exports.

## Constraints
- Frontend only. Architecture frozen. Do NOT touch backend/. Consume existing lib/ contract; never edit lib/.
- Dev server already running. Verify with `cd frontend && npx tsc --noEmit` ONLY. No install/build/dev.
- Keep premium look, existing animations, the "Preparing AI Brief…" state, stable keys, a11y.
- Don't break /brief, /explore, /students/[id], student journey.

## Problem 1 — Workspace duplicates the queue; won't scale
- /brief stays the Daily Priority Queue (ranked "who to call today" worklist).
- /workspace (CounsellorWorkspace) becomes the master hub. Tabs:
  - REMOVE "Priority Queue" tab (dup of /brief).
  - REMOVE per-student "AI Brief" + "Student Detail" tabs (they move to the detail page).
  - Students (default): searchable/filterable GRID of ALL student cards, scales to 100. Card =
    name+initials/avatar, band+score, stage, INTERPRETED primary concern, one-line "why now".
    Search box + filters (band, concern/stage). Click card → navigate to /students/[id]
    (NOT inline detail).
  - Insights: aggregate funnel rollup (OpportunityInsights — the former Manager view; 403 fixed).
  - Opportunities: aggregate product opportunities across students.
  - Learning Loop: aggregate recorded outcomes feeding back.
- /students/[id] (StudentDetailView) = the master-detail target; add "← Back to workspace".

## Problem 2 — Counsellor view isn't readable/actionable
- AI Brief narrative now populates — present it as the prominent LEAD (briefing, not dashboard).
- Interpret EVERY signal into plain language + an action (new helper components/counsellor/interpret.ts).
  Concerns ranked by severity (HIGH first), each with a what-to-do line; de-emphasise NONE/LOW.
  Never show a raw enum or a lone number without meaning.
- Explain the readiness score in plain language for its band (what it means + what to do now).
- "Why this recommendation?" = clear human explanation (Claude reasoning + contribution breakdown).
- Goal: 30s on the screen → counsellor knows who the student is, their #1 blocker, exactly how to open.

## KEY DATA FINDING (contract)
- Counsellor list data comes ONLY from `useBrief()` → `BriefResponse.queue: DecisionSummary[]`.
  Backend BriefService maps the counsellor's FULL roster (findByCounsellorId) into the queue,
  sorted by an urgency rankScore. So the queue already = ALL the counsellor's students, ranked.
- There is NO separate "all students" endpoint in the frozen contract.
- DecisionSummary = { studentId, studentName, readiness, band, primaryBlocker, nextBestAction,
  recommendedOwner }. It has NO `currentStage` field. Stage lives only on
  StudentDetailResponse.currentStage (per-student fetch). → The grid card cannot show a true
  funnel stage from the list payload; it will use band + interpreted concern + owner as the
  scannable facets and filter on those. (Contract gap to report.)
- Differentiation that removes duplication:
  - /brief = ranked vertical worklist (QueueCard rows, priority order) — a worklist.
  - /workspace Students = searchable/filterable card GRID (directory framing) → deep-links to detail.
  Same source, genuinely different surface/interaction/purpose; the duplicate tab is removed.

## Verify
`cd frontend && npx tsc --noEmit` must pass.
