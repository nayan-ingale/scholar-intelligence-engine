# Feature Plan — Counsellor-experience redesign

## 1. Goal / Outcome
Make the counsellor surface scale and read like a pre-call briefing.
- /brief = ranked worklist. /workspace = directory + aggregate rollups. /students/[id] = one student.
- No duplicated list. Grid scales to 100 via search + filters.
- Detail page leads with the AI Brief narrative; every signal is interpreted into plain English +
  an action; the readiness score and the "why" are explained in human terms.

## 2. Scope (in / out)
IN:
- New: components/counsellor/interpret.ts (signal → plain-language interpretation + action + severity).
- New: components/counsellor/students-grid.tsx (searchable/filterable card grid of all students).
- Rewrite: counsellor-workspace.tsx tabs → Students (default) · Insights · Opportunities · Learning Loop.
  Remove Priority Queue / per-student AI Brief / Student Detail tabs and all per-student scaffolding
  (StudentSwitcher, StudentScope, AiBriefTab, DetailTab) that duplicated the detail page.
- Enhance: student-detail-view.tsx → reorder so the AI Brief (briefing) leads; add a "Signal read"
  interpreted block; change back-link to "Back to workspace".
- Enhance: profile-summary.tsx → replace bare meters/`Concern: HIGH` chips with interpreted readout
  (engagement/trust posture sentence + ranked interpreted concerns) using interpret.ts.
- Enhance: ai-brief-card.tsx → add a plain-language readiness-score explainer line near the trust/
  concern row (band meaning + what to do).
- Aggregate the Opportunities + Learning Loop tabs across ALL students in the queue (not one).
- index.ts: export the new pieces.

OUT: lib/ changes, backend, new endpoints, /brief redesign (keep), /explore, student components,
manager panels' internals, new npm deps.

## 3. Approach / Architecture
- Data: workspace reads `useBrief()` once → `queue: DecisionSummary[]` (full roster). Students grid,
  Opportunities (needs from blockers), and Learning Loop all derive from this single list. Insights
  reads `useManagerOpportunities()` (unchanged OpportunityInsights, header=false).
  - Opportunities/Learning across all students: the per-student aiBrief.opportunities / outcomes are
    only available via per-student fetch, which doesn't scale to 100 parallel queries. So:
    - Opportunities tab = OpportunitiesPanel fed the full queue (its "Needs follow-up" is queue-derived
      and already aggregate); product-opportunities list shows aggregate when present. This is the
      aggregate framing the panel was built for.
    - Learning Loop tab = an aggregate explainer + the loop mechanics (LearningLoopPanel). Per-student
      outcome history needs a per-student fetch the contract doesn't batch; show the aggregate loop
      view (mechanics + empty-but-truthful state) rather than fabricating data. Report this gap.
- interpret.ts is PURE (no JSX, no hooks) — returns typed descriptors the cards render. Keeps colour
  decisions as token class names, severity as an enum, ordering deterministic.
- StudentsGrid: client component. Local state for search string + band filter + concern filter.
  useMemo to filter. Responsive grid (1/2/3 cols). Card = Link to /students/[id]. Stagger entrance.
  Empty state when filters match nothing. Result count. Keyboard accessible (cards are <Link>).
- Detail reorder: Back-to-workspace link; AI Brief hero first (lead), then Decision Intelligence,
  Profile Summary (now interpreted), Advisor Profile, Profile Fit, Outcome. Keep AiBriefPreparing.

## 4. Signal interpretation model (interpret.ts) — Problem 2 core
Severity enum: "critical" | "watch" | "neutral" | "positive". Ordering: critical → watch → positive
→ neutral; NONE/LOW concerns demoted.
- Concern levels (ConcernLevel HIGH/MED/LOW/NONE) per concern key (financial, roi, visa, placement,
  country, courseFit, scholarshipInterest) → { title, sentence, action, severity, tone, icon }.
  e.g. visa HIGH → title "Visa is their biggest worry", sentence "They've raised visa concerns
  repeatedly.", action "Open by addressing Leap's visa success rate before universities.", critical.
  financial LOW → "Cost isn't a major blocker — don't over-index on scholarships.", positive.
- Conversation posture from engagement/trust/confidence (0–100) → one combined human sentence
  ("Highly engaged and trusts the advisor — ready for a direct, warm conversation.") + a stance.
- Readiness explainer: (score, band) → { headline (e.g. "78 · Warm — close to ready"), meaning,
  action } per band (HOT/WARM/COOL/AT_RISK).
- Helpers return data only; components map severity→token classes already defined (band-risk,
  warning, info, success, muted). No raw hex.

## 5. Files to touch
- ADD  components/counsellor/interpret.ts
- ADD  components/counsellor/students-grid.tsx
- EDIT components/counsellor/counsellor-workspace.tsx        (tabs rewrite, grid, aggregate tabs)
- EDIT components/counsellor/student-detail-view.tsx          (reorder lead, interpreted block, back link)
- EDIT components/counsellor/profile-summary.tsx              (interpreted signals readout)
- EDIT components/counsellor/ai-brief-card.tsx                (readiness-score explainer line)
- EDIT components/counsellor/index.ts                         (exports)
(app/workspace, app/brief, app/students/[id] pages unchanged — they just mount the components.)

## 6. Edge cases / states
- queue empty → grid empty state "all caught up"; filters-no-match → distinct empty.
- signals/aiBrief absent → interpret.ts returns nothing for those; cards self-hide (no hollow blocks).
- No stage on DecisionSummary → grid filters on band + concern (not stage); card shows band+concern+why.
- AI Brief still preparing → keep AiBriefPreparing; detail lead falls back to existing empty state.
- Long names / many concerns → truncate, wrap, line-clamp; cards fixed-ish height for scan.

## 7. Verification plan
- `cd frontend && npx tsc --noEmit` green.
- Self-audit: tokens only (no hex), stable keys (studentId / stable string keys), interactive
  elements accessible (Links + labelled inputs + aria on meters), no console.log, no `any` w/o note,
  named exports, existing animations preserved, AiBriefPreparing preserved.
- Manual reasoning: /brief unchanged; /workspace has 4 tabs, Students default, grid → /students/[id];
  detail leads with briefing + interpreted signals + back-to-workspace.

## 8. Rollback / risk
Low risk: additive helper + grid; workspace rewrite is self-contained (same data hooks); detail/
profile edits are presentational reorders. No lib/contract/route changes. Revert = restore the 4
edited files + delete 2 new files.
