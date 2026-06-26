# Scholar Decision Intelligence — Scoring Calibration Reference

**Audience:** counsellors and founders. **Purpose:** explain every number the Decision Engine
produces, exactly how it is computed, and where the line sits between what the AI does and what
the engine does.

---

## The Golden Rule (read this first)

> **The Decision Engine owns every number. The AI owns only facts and prose.**

- **AI (Claude) produces FACTS and PROSE only.** It reads the conversation and fills in profile
  fields (budget, country preference, CGPA, etc.), notes whether a concern was *raised*, and
  writes human-readable explanations. That is all.
- **The Engine produces every SCORE.** Readiness, Interest, Trust, Profile Fit, Confidence, and
  Concern Severity are all computed by fixed arithmetic from those facts. No score is ever an AI
  free-pick. Every score is deterministic, repeatable, and broken down into named contributions
  that sum to the total.

If you ever see a score you cannot explain, it is a bug — every point traces to a line in the
breakdown below.

---

## How to read every score

Each score is built the same way:

1. Start from a baseline (often 0).
2. Add a set of **contributions**. Each contribution is one named signal worth a fixed number of
   points, and each is **saturating** — it stops growing past its cap (e.g. "Universities viewed"
   never exceeds 18 points no matter how many are viewed).
3. Clamp the total to **0–100** and round to a whole number.
4. Emit one breakdown line per non-zero contribution. **The lines always sum to the score.**

"min(cap, formula)" below means: compute the formula, but never count more than the cap.

---

## 1. Readiness

**Plain language:** *How close is this student to applying / paying — right now?* This is the
headline number counsellors triage on. It blends where the student is in the funnel, their hard
commitment actions, and the engine's own Interest / Trust / Confidence reads, minus drag from
serious concerns.

**Bands:**

| Band | Range | Meaning |
|---|---|---|
| **HOT** | 80–100 | Ready to act; prioritise. |
| **WARM** | 60–79 | Engaged, moving; nurture. |
| **COOL** | 40–59 | Interested but uncommitted. |
| **AT_RISK** | 0–39 | Stalled or churning; intervene. |

**Inputs and weights.** Readiness starts at a **baseline of 8**. Each signal contributes
`weight × normalised-value`. The weights live in a configurable signal-weight table; when a weight
is not set, the engine uses a **default weight of 5.0**. Normalised value is always 0–1.

| Signal | Normalised value | Weight key | Sign |
|---|---|---|---|
| Counselling stage | stage progress: Exploring .15, Shortlisting .35, Counselling .60, Application .85, Admits+ 1.0, Dropped .05 | STAGE | + |
| Paid (fee / deposit) | 1.0 if any payment | PAYMENT | + |
| Counsellor session booked | 1.0 if booked | BOOKING | + |
| Attended counselling | 1.0 if attended | ATTENDANCE | + |
| Colleges shortlisted | min(1, shortlistCount / 4) | SHORTLIST | + |
| Courses liked | min(1, likedCount / 5) | LIKE | + |
| Documents uploaded | min(1, documentsCount / 3) | DOCS | + |
| Financing in progress | 0.6 if financing engaged | FINANCING | + |
| Colleges removed (dissatisfaction) | min(1, removedCount / 3) | SHORTLIST_FEEDBACK | **−** |
| Engagement (engine interest) | Interest score / 100 | CHAT_ENGAGEMENT | + |
| Trust in guidance | Trust score / 100 | TRUST | + |
| Exploration depth | min(1, (viewed×0.6 + compared×1.0 + filters×0.5) / 8) | EXPLORATION_DEPTH | + |
| Stated intent / confidence | Confidence score / 100 | STATED_INTENT | + |
| Financial concern (derived) | drag | — | **−** |
| Country uncertainty (derived) | drag | — | **−** |
| Course-fit doubt (derived) | drag | — | **−** |

**Concern drags** use the *engine-derived* severities (see §6), not the raw AI concerns:
HIGH = −8, MEDIUM = −4, LOW/NONE = 0.

**Worked example** (all weights at the default 5.0; student in Counselling stage, booked + attended,
3 shortlisted, 2 liked, Interest 60, Trust 55, Confidence 50, exploration depth ~0.5, one MEDIUM
financial concern):

| Line | Calculation | Points |
|---|---|---|
| Baseline | — | 8 |
| Counselling stage | 5.0 × 0.60 | 3 |
| Counsellor session booked | 5.0 × 1.0 | 5 |
| Attended counselling | 5.0 × 1.0 | 5 |
| Colleges shortlisted | 5.0 × min(1, 3/4)=0.75 | 4 |
| Courses liked | 5.0 × min(1, 2/5)=0.4 | 2 |
| Engagement (engine interest) | 5.0 × 0.60 | 3 |
| Trust in guidance | 5.0 × 0.55 | 3 |
| Exploration depth | 5.0 × 0.50 | 3 |
| Stated intent / confidence | 5.0 × 0.50 | 3 |
| Financial concern (derived) | MEDIUM | −4 |
| **Total** | | **35 → AT_RISK** |

(Individual lines are rounded for display; the engine sums the unrounded terms then rounds once,
so a display total can differ by ±1 from adding the shown rows.)

**What the AI does / does NOT do:** The AI does **not** set readiness or any of its inputs. It only
supplies the underlying facts (profile fields, whether concerns were raised) and writes the prose
explanation. **Readiness is 100% engine-computed and deterministic.**

---

## 2. Interest

**Plain language:** *How actively is this student exploring and engaging?* Pure observable
behaviour — time on platform, things viewed/compared/liked/shortlisted, filters used, and how much
they chat. It says nothing about whether they trust us or fit a university; just energy and
activity.

**Inputs and weights** (start at 0, each saturating, clamp 0–100):

| Signal | Formula | Cap |
|---|---|---|
| Time spent exploring | round(timeSpentSec / 30) | 20 |
| Universities viewed | viewedCount × 3 | 18 |
| Courses liked | likedCount × 4 | 16 |
| Colleges shortlisted | shortlistCount × 5 | 16 |
| Filters applied | round(filtersCount × 3.5) | 10 |
| Universities compared | comparedCount × 6 | 12 |
| Chat engagement depth | round(chatMessageCount × 2.5) | 18 |

Counts come from the insight lists and are null-safe (missing → 0). A line appears only when its
points are non-zero.

**Worked example** (300s on platform, 4 viewed, 2 liked, 3 shortlisted, 2 filters, 1 compared,
6 chat messages):

| Line | Calculation | Points |
|---|---|---|
| Time spent exploring | min(20, round(300/30)=10) | 10 |
| Universities viewed | min(18, 4×3=12) | 12 |
| Courses liked | min(16, 2×4=8) | 8 |
| Colleges shortlisted | min(16, 3×5=15) | 15 |
| Filters applied | min(10, round(2×3.5)=7) | 7 |
| Universities compared | min(12, 1×6=6) | 6 |
| Chat engagement depth | min(18, round(6×2.5)=15) | 15 |
| **Total** | | **73** |

**What the AI does / does NOT do:** The AI does **not** pick the interest number. It records the
counts of activity (which it observes from the session). **The score is engine arithmetic.**

---

## 3. Trust

**Plain language:** *How deep is the relationship and commitment?* Whether the student talks at
length, shares profile details, books and attends sessions, uploads documents, engages financing,
and opens up about concerns — minus a penalty for removing colleges (a churn signal).

**Inputs and weights** (start at 0, each saturating, clamp 0–100):

| Signal | Formula | Cap |
|---|---|---|
| Conversation depth | chatMessageCount × 3 | 22 |
| Profile information shared | round(knownProfileFields × 2.5) | 20 |
| Booked a counsellor session | 18 if booked | 18 |
| Attended counselling | 16 if attended | 16 |
| Documents uploaded | documentsCount × 4 | 12 |
| Engaged with financing | 6 if financing | 6 |
| Shared concerns openly | concernsRaisedCount × 5 | 10 |
| Colleges removed | −(removedCount × 4) | −10 |

- **knownProfileFields** = how many of the 15 StudentProfile fields are filled (0 if no profile).
- **concernsRaisedCount** = how many of the 6 concerns were raised (non-null and not NONE).

**Worked example** (6 chat messages, 8 profile fields known, booked + attended, 2 documents,
no financing, 2 concerns raised, 1 college removed):

| Line | Calculation | Points |
|---|---|---|
| Conversation depth | min(22, 6×3=18) | 18 |
| Profile information shared | min(20, round(8×2.5)=20) | 20 |
| Booked a counsellor session | 18 | 18 |
| Attended counselling | 16 | 16 |
| Documents uploaded | min(12, 2×4=8) | 8 |
| Shared concerns openly | min(10, 2×5=10) | 10 |
| Colleges removed | −min(10, 1×4=4) | −4 |
| **Total** | | **86** |

**What the AI does / does NOT do:** The AI does **not** assign a trust level. It populates profile
fields and flags which concerns were raised; the engine counts and weights them. **The score is
fully deterministic.** (Note: legacy AI trust/confidence/engagement fields still exist on the
record but are now engine-written outputs — the AI is no longer authoritative for them.)

---

## 4. Profile Fit

**Plain language:** *How well does this student match the universities they have actually
shortlisted?* It is assessed only against their own shortlist — not the whole catalogue — across
budget, academics, backlogs, English test, and country preference.

**Guardrail:** if the student has **no shortlist** or **no profile**, the score is **0** with a
single line *"No shortlist yet — fit not assessable."* This is honest absence-of-data, not a low
fit.

**How it is built:** for each shortlisted university the engine scores five components (each 0–100),
then **averages each component across the shortlist** and scales it by its weight. The weighted
lines sum to the final score.

| Component | Weight | Rule |
|---|---|---|
| Budget alignment | 0.30 | tuition ≤ budget → 100; tuition ≤ budget×1.25 → 60; else 20. (Budget unknown → neutral 60.) |
| Academic match | 0.25 | From CGPA/percentage vs ranking (see below). Unparseable → neutral 60. |
| Backlog compatibility | 0.15 | backlogs ≤ 2 (or unknown) → 100; else rank > 30 → 70, otherwise 35. |
| English test fit | 0.15 | Compatible → 100, else 45. Compatible = uni needs no exam, OR student has a real English test (and, if a min score is required and known, meets it). |
| Country match | 0.10 | uni country = student's preference → 100; student is flexible/open → 70; else 45. |

**Academic match detail** (CGPA on a 10 scale; "80%" is read as 8.0):
- CGPA ≥ 8 (top student): rank ≤ 20 → 100, else 90.
- CGPA ≥ 6.5: rank ≤ 20 → 60, rank ≤ 40 → 85, else 90.
- CGPA < 6.5: rank ≤ 20 → 30, else 70.

**Worked example** — one shortlisted university, budget 30 LPA, tuition 28 LPA, CGPA 8.2,
rank 15, 0 backlogs, has IELTS, country matches:

| Component | Raw (0–100) | × weight | Line points |
|---|---|---|---|
| Budget alignment | 100 (28 ≤ 30) | × 0.30 | 30 |
| Academic match | 100 (CGPA≥8, rank≤20) | × 0.25 | 25 |
| Backlog compatibility | 100 (0 backlogs) | × 0.15 | 15 |
| English test fit | 100 (has IELTS) | × 0.15 | 15 |
| Country match | 100 (matches) | × 0.10 | 10 |
| **Total** | | | **95** |

With multiple universities, each component is the average of that component across the shortlist
before scaling — so adding a poorly-matched university pulls the relevant component(s) down.

**What the AI does / does NOT do:** The AI does **not** judge fit. It extracts the facts (budget,
CGPA string, backlogs, English test, country preference) and the engine compares them against the
university catalogue data. **The score is deterministic arithmetic.**

---

## 5. Confidence

**Plain language:** *How well do WE understand this student?* This is not about the student's
confidence — it is the engine's own self-assessment of how much reliable signal it has to stand on.
Low confidence means "treat the other scores with caution; we don't know enough yet."

**Inputs and weights** (start at baseline 20, clamp 0–100):

| Signal | Formula | Cap |
|---|---|---|
| Baseline | — | 20 |
| Profile fields known | knownProfileFields × 3 | 30 |
| Conversation depth | chatMessageCount × 3 | 20 |
| Funnel signal density | funnelDensity × 4 | 20 |
| Conversation summary captured | 5 if a summary exists | 5 |
| Prior outcome ground-truth | 5 if prior outcomes exist | 5 |
| Clear blocker identified | +5 if a (non-NONE) blocker is known | 5 |

- **funnelDensity** = how many of these are true: any payment, booking, attendance, any shortlist,
  any like, any document, financing — so it ranges 0–7.
- The blocker bonus only applies when Confidence is computed with a known blocker. In the Readiness
  path the engine computes Confidence with no blocker, so that +5 does not apply there.

**Worked example** (8 profile fields, 6 chat messages, funnel density 4, summary present, no prior
outcomes, no blocker):

| Line | Calculation | Points |
|---|---|---|
| Baseline | — | 20 |
| Profile fields known | min(30, 8×3=24) | 24 |
| Conversation depth | min(20, 6×3=18) | 18 |
| Funnel signal density | min(20, 4×4=16) | 16 |
| Conversation summary captured | 5 | 5 |
| **Total** | | **83** |

**What the AI does / does NOT do:** The AI does **not** set confidence and there is **no AI blend**.
The engine measures how much factual signal it has (fields, chat depth, funnel actions, summary,
prior outcomes). **The score is fully deterministic.**

---

## 6. Concern Severity

**Plain language:** *How serious is each worry the student raised?* The AI can detect that a concern
was *raised* in conversation, but it does **not** rate how bad it is. The engine sets the final
severity (NONE / LOW / MEDIUM / HIGH) by checking the raised flag against hard facts (budget vs
tuition, university rankings, whether a country is even chosen, how many colleges were removed).

A concern is **"raised"** when the AI marks it non-null and not NONE. From there:

| Concern | HIGH when… | MEDIUM when… | LOW when… | NONE |
|---|---|---|---|---|
| **Financial** | raised AND budget < cheapest shortlisted tuition | raised AND scholarship interest | raised (otherwise) | not raised |
| **ROI** | — | raised AND any shortlisted rank > 35 | raised (otherwise) | not raised |
| **Visa** | — | raised | — | not raised |
| **Placement** | — | raised AND any shortlisted rank > 35 | raised (otherwise) | not raised |
| **Country** | raised AND no country preference set | raised (otherwise) | — | not raised |
| **Course fit** | raised AND ≥ 2 colleges removed | raised (otherwise) | — | not raised |

These engine-derived severities — not the raw AI concerns — are what feed Readiness (as drags, §1)
and downstream blocker logic.

**Worked example** — student raised a financial concern, budget 25 LPA, cheapest shortlisted
tuition 30 LPA → **Financial = HIGH** (budget < tuition). Same student raised a course-fit concern
having removed 3 colleges → **Course fit = HIGH** (removedCount ≥ 2). In Readiness this contributes
−8 (financial) and −8 (course-fit) drag.

**What the AI does / does NOT do:** The AI does **only** "was this concern raised, yes/no" and the
prose around it. **The engine owns the severity level entirely**, deterministically, from facts.

---

## Stability guarantees

These properties hold for every score above and are what make the engine trustworthy and
auditable:

1. **Same inputs → same score, always.** The scorers are pure functions (no randomness, no time,
   no I/O, no AI free-picks). Re-running the engine on identical facts yields the identical number
   and the identical breakdown. Numbers do not drift between runs.

2. **One field moves only its own dimension.** Each input feeds a fixed, named contribution.
   Changing a single fact moves exactly the score(s) that depend on it and nothing else:
   - More universities *viewed* → moves **Interest** (and, via Interest, Readiness). It does not
     touch Trust or Profile Fit.
   - More *profile fields* known → moves **Trust** and **Confidence**. It does not touch Interest.
   - A different *budget* → moves **Profile Fit** and possibly the **Financial concern** severity.
     It does not touch Interest or Trust.
   There are no hidden cross-couplings beyond the documented ones (Readiness explicitly consumes
   Interest, Trust, Confidence, and the derived concerns — and those dependencies are shown in §1).

3. **Every point is explainable.** Each score ships with its full contribution breakdown, and the
   lines sum to the total. There is no unexplained residual and no "model magic." If a number looks
   wrong, the breakdown shows precisely which signal produced it.

4. **Saturating and clamped.** Every contribution has a cap and every score is clamped to 0–100, so
   no single signal can run away and no extreme input can push a score out of range.

5. **The AI cannot move a score directly.** The AI only changes *facts* (profile fields, concern
   raised-flags) and writes *prose*. Any score change is the deterministic consequence of a fact
   change — never an AI judgement call.
