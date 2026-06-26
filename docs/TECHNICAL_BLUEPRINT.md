# Scholar Decision Intelligence — Technical Design & Execution Blueprint

> **Status:** Draft v1 — awaiting CTO/founder approval. **No code is written until this is approved.**
> **Author:** Founding Engineer / Staff Architect (hackathon)
> **Date:** 2026-06-26
> **One line:** An AI **decision layer** that sits above Leap's operational systems and answers *"what should happen next?"* for every student — **before** the next interaction.

> ⚠️ **STACK SUPERSEDED — build from `docs/LOW_LEVEL_DESIGN.md`.**
> Backend is now **Java 21 · Spring Boot · Spring Data JPA · Hibernate · PostgreSQL** (NestJS and Prisma are **removed**). Frontend stays Next.js 14 + shadcn; AI stays **live `claude-opus-4-8`** only. This blueprint is the **product/strategy** doc — its **Sections 2, 3, 4, 10, 11** describe the earlier TypeScript/NestJS/Prisma draft and are **superseded by the LLD** (§4 folder layout · §5 Java packages · §6–§7 JPA entities · §8–§13 APIs/DTOs/engine/Claude gateway). The product reasoning (§0–§1, §6 archetypes, §18–§25) still stands.

---

## 0. Positioning (the non-negotiables this build defends)

Grounded in the research corpus (`Leap_AI_*`, `Scholar_System_Interaction_Blueprint`, `Leap_Adversarial_Verification`, `Leap_Final_Build_Decision`):

- **The genuine gap (adversarially verified).** Gangajal = *retrospective* conversation-risk + LLM blocker + owner attribution (diagnostic, WhatsApp/call-only, computed in BigQuery). flyer = *B2B* paying-intent + criticality NBA. Airo = profiling. `mapEventDto` = a static event→string lookup. **No system on the Scholar B2C funnel fuses journey-wide behaviour into a *prospective, prescriptive, unified* pre-interaction recommendation.** That is precisely what we build.
- **The frame that de-risks the pitch:** "We already do score-driven prioritisation + NBA for agents (GeeBee/flyer). We do **not** do it for students. This ports that proven pattern to the larger B2C funnel, retargeted from paying-intent → **pre-application conversion-intent**."
- **The number we attack:** 20% of "likes" → applications (internal target 35%). Same CAC, more revenue.
- **Honesty guardrails (do not violate, even in the demo):**
  - **No admit-chance prediction** — it does not exist in Leap's code; we never fabricate one.
  - **No university comparison feature** — does not exist; don't invent it.
  - Score is a **transparent weighted rule model**, not a trained ML model. The LLM does *reasoning/language*, not the score.
  - `likelihood_to_start_application` is a **counsellor-entered label** in reality → in our sim it is used as a *validation/ground-truth* signal, never as a scoring feature (leakage).
- **Standalone, zero production dependency.** Own DB, own APIs, own mock data. Reuse Leap's *patterns* (flyer scoring shape, synapse gateway shape, scholar-portal card shape, Gangajal signal shape) as references only.

---

## 1. Overall Architecture

A **decision layer above operational systems** — it reads behaviour, decides, and (in the future) writes back into existing rails (CRM task / WhatsApp / AI-call). For the demo, the "operational systems" are simulated inside our own DB.

```
            ┌───────────────────────────────────────────────────────────────┐
            │                    SCHOLAR DECISION INTELLIGENCE                │
            │                                                                 │
  Mock      │   ┌──────────────┐    ┌────────────────────┐                   │
  Student   │   │  Behaviour    │    │  DECISION ENGINE   │   ┌────────────┐  │
  Journey ──┼──▶│  Event Store  │──▶ │  (deterministic)   │──▶│  AI         │  │
  Simulator │   │ (normalized   │    │  • Readiness 0-100 │   │  REASONING  │  │
            │   │  signal log)  │    │  • Signal weights  │   │  LAYER      │  │
            │   └──────────────┘    │  • Blocker rules   │   │ (Claude via │  │
            │          ▲            │  • NBA candidates  │   │  gateway)   │  │
            │          │            │  • Owner/Channel   │   │ → why,      │  │
            │   ┌──────┴───────┐    │    heuristics      │   │   blocker,  │  │
            │   │ Learning Loop │    └────────┬───────────┘   │   owner,    │  │
            │   │  (outcomes →  │             │               │   channel,  │  │
            │   │   signals +   │             ▼               │   talking   │  │
            │   │   weight tune)│    ┌────────────────────┐   │   points,   │  │
            │   └──────▲───────┘    │  Decision Snapshot  │◀──│   NBA,      │  │
            │          │            │  (persisted per day)│   │   confidence│  │
            │          │            └────────┬───────────┘   └────────────┘  │
            │          │                     │                                │
            │   ┌──────┴─────────────────────▼────────────────────────────┐  │
            │   │                    REST API (Node/Nest)                  │  │
            │   └──────────────────────────┬───────────────────────────────┘ │
            └──────────────────────────────┼───────────────────────────────┘
                                           │
        ┌──────────────┬──────────────────┼──────────────────┬──────────────┐
        ▼              ▼                   ▼                  ▼              ▼
  Daily Action    Student Detail     Counsellor          Manager        Outcome
  Brief           (decision card)    Workspace           Workspace      Capture
  (morning queue)                    (work-through)      (team view)    (learning loop)
```

**Design principles**
1. **Deterministic score, LLM reasoning.** The 0–100 readiness number is computed by pure, inspectable code (defensible "why this number"). Claude explains it, infers the blocker narrative, and prescribes the action. This is the single most important architectural decision — it keeps the demo *credible* and *reproducible*.
2. **Augment, never replace.** The engine reads the same signals operational systems consume and emits a recommendation that *would* plug into CRM/WhatsApp/AI-call rails. We show the seam (a `DeliveryAdapter` interface) without building the integrations.
3. **Snapshot, don't recompute on read.** A `Decision` is computed and **persisted per student per "day"** so the Daily Brief is instant and the learning loop has a history to learn from.
4. **Everything seeded + deterministic.** Seeded RNG, fixed "today" date, pre-warmed reasoning → the live demo never depends on timing or a flaky network round-trip mid-presentation.

---

## 2. Folder Structure

A pnpm + Turborepo monorepo. Modular by package = the "backend should be modular + scalable" requirement, satisfied without Kotlin/Spring overhead.

```
scholar-decision-intelligence/
├─ TECHNICAL_BLUEPRINT.md            ← this file
├─ package.json                      ← pnpm workspace root
├─ pnpm-workspace.yaml
├─ turbo.json
├─ docker-compose.yml                ← Postgres 16 (zero-setup local)
├─ .env.example                      ← ANTHROPIC_API_KEY, DATABASE_URL
│
├─ apps/
│  ├─ web/                           ← Next.js 14 (App Router) — the whole UI
│  │  ├─ app/
│  │  │  ├─ (auth)/login/            ← seeded role login (counsellor/manager)
│  │  │  ├─ brief/                   ← Daily Action Brief (counsellor home)
│  │  │  ├─ students/[id]/           ← Student Detail (decision card)
│  │  │  ├─ workspace/               ← Counsellor Workspace (queue + work-through)
│  │  │  ├─ manager/                 ← Manager Workspace (team view)
│  │  │  └─ api/                     ← thin BFF route handlers → apps/api
│  │  ├─ components/                 ← DecisionCard, ReadinessGauge, QueueCard…
│  │  └─ lib/                        ← TanStack Query hooks, fetch client
│  │
│  └─ api/                           ← NestJS (modular services)
│     └─ src/modules/
│        ├─ students/                ← profiles, timeline, journey
│        ├─ signals/                 ← behaviour event ingestion + read models
│        ├─ decisions/               ← orchestrates engine + reasoning + snapshot
│        ├─ brief/                   ← daily brief assembly per counsellor
│        ├─ outcomes/                ← learning loop write + re-score
│        ├─ manager/                 ← team aggregates
│        └─ llm/                     ← Claude gateway (synapse-style)
│
├─ packages/
│  ├─ db/                            ← Prisma schema + client + migrations
│  ├─ engine/                        ← PURE decision logic (no I/O, unit-tested)
│  │  ├─ scoring.ts                  ← weighted readiness score + contributions
│  │  ├─ blockers.ts                 ← rule-based primary-blocker inference
│  │  ├─ nba.ts                      ← candidate next-best-actions
│  │  └─ routing.ts                  ← owner + channel heuristics
│  ├─ llm/                           ← provider-agnostic gateway (Claude primary)
│  │  ├─ gateway.ts                  ← reason(context) → DecisionReasoning
│  │  ├─ schema.ts                   ← Zod schema for structured output
│  │  └─ prompts.ts                  ← frozen system prompt (cacheable)
│  ├─ shared/                        ← Zod DTOs, enums, types (FE+BE share these)
│  └─ simulator/                     ← journey + behaviour-event generators + seed
│     ├─ archetypes.ts               ← the 12–15 student stories
│     ├─ journey.ts                  ← stage-machine journey generator
│     ├─ events.ts                   ← behaviour event emission
│     └─ seed.ts                     ← writes the whole demo world to Postgres
│
└─ docs/                            ← demo-script.md, ERD.png export (optional)
```

---

## 3. Tech Stack

| Layer | Choice | Why |
|---|---|---|
| **Language** | TypeScript (strict) end-to-end | One language, shared Zod contracts FE↔BE, fast solo iteration |
| **Frontend** | Next.js 14 App Router · React 18 · Tailwind + **shadcn/ui** · TanStack Query · Recharts · lucide-react | Looks like a clean Leap internal tool (scholar-portal is already Next.js); shadcn gives a dense, professional CRM look fast |
| **Backend** | **NestJS** (modular DI) | "Modular + scalable" requirement; clean module boundaries map 1:1 to the domains |
| **DB** | **PostgreSQL 16** + **Prisma** | Mirrors Leap's Postgres + JPA story; Prisma = fast schema + typed client; pgvector-ready for the learning-loop fast-follow |
| **AI layer** | **Anthropic SDK** (`@anthropic-ai/sdk`) behind a `packages/llm` gateway | Mirrors synapse; one swap-point; **Claude `claude-opus-4-8`** primary |
| **Validation** | **Zod** (shared `packages/shared`) | One schema → API DTOs + LLM structured-output schema + FE types |
| **Async/jobs** | In-process queue for brief generation (no Redis needed for demo) | Keep infra to `docker-compose up postgres` |
| **Auth** | Seeded users + signed cookie session, role-gated (counsellor/manager) | Demo-grade; mirrors scholar-portal role gating |
| **Tests** | Vitest on `packages/engine` (the scoring is the credibility surface) | Deterministic score must be provably correct |
| **Run** | `docker-compose up -d` (pg) → `pnpm db:push && pnpm seed` → `pnpm dev` | One-command bring-up for demo day |

### AI specifics (locked against the current Claude API)
- **Model:** `claude-opus-4-8` (most capable; 1M context). Optional cost/latency lever for batch brief generation: `claude-sonnet-4-6` — exposed as a one-line gateway config, **default opus**.
- **Determinism:** `temperature`/`top_p`/`top_k` are **removed on `claude-opus-4-8` (sending them = 400).** We get reproducible-enough output from **(a)** Zod-constrained structured output, **(b)** a frozen, prompt-cached system prompt, **(c)** `output_config: { effort: "low" | "medium" }`. No temperature knob exists — the blueprint does not pretend otherwise.
- **Thinking:** `thinking: { type: "adaptive" }` + `output_config.effort`. **No `budget_tokens`** (400 on opus-4-8).
- **Structured output:** `client.messages.parse({ ..., output_config: { format: zodOutputFormat(DecisionReasoningSchema) } })` → validated object, SDK retries on schema mismatch.
- **Prompt caching:** `cache_control: { type: "ephemeral" }` on the frozen system prompt + scoring rubric so the 15-student daily brief reuses one cached prefix (~90% cheaper, faster).
- **Streaming:** `client.messages.stream()` for on-demand "regenerate reasoning" in Student Detail (talking points stream in — great demo moment).
- **Observability:** every request/response logged to an `llm_interaction` table (mirrors synapse `log-interaction-details`).

---

## 4. Database Schema

Entity names deliberately echo Leap's real entities (`PreUserCounseling`, `StudentPreferenceColleges`, `AppointmentEvent`, `Milestone`, `ScholarPaymentOrder`, `EducationFinancing`, `ShortlistFeedback`) so the demo reads as a credible Scholar system — but it is our own clean schema.

```prisma
// ---------- People ----------
model Counsellor { id String @id @default(cuid())  name String  email String @unique
  role Role  managerId String?  manager Manager? @relation(fields:[managerId],references:[id])
  weeklyCapacity Int @default(40)  students Student[]  outcomes Outcome[] }

model Manager { id String @id @default(cuid())  name String  email String @unique
  counsellors Counsellor[] }

enum Role { COUNSELLOR FINANCE_COUNSELLOR MANAGER }

// ---------- Student & funnel state ----------
model Student {
  id String @id @default(cuid())
  name String  city String  targetCountry String  targetIntake String
  degreeLevel String  budgetLpa Int  archetype String        // story key (seed only)
  counsellingStage Stage  stageRank Float                     // mirrors PreUserCounseling
  leadQuality LeadQuality                                     // HOT/WARM/COLD/COMMITTED (context only)
  applicationBlocker String?                                  // manual enum (context for LLM)
  likelihoodLabel Int?                                        // GROUND TRUTH only — never a feature
  counsellorId String  counsellor Counsellor @relation(fields:[counsellorId],references:[id])
  createdAt DateTime
  // relations
  shortlist        ShortlistCollege[]
  likedCourses     LikedCourse[]
  shortlistFeedback ShortlistFeedback[]
  appointments     AppointmentEvent[]
  milestones       Milestone[]
  payments         PaymentOrder[]
  financing        EducationFinancing[]
  documents        StudentDocument[]
  scholarships     ScholarshipApplication[]
  conversations    ConversationSummary[]   // call / WhatsApp summaries (Gangajal-style)
  behaviourEvents  BehaviourEvent[]
  decisions        Decision[]
  outcomes         Outcome[]
}

enum Stage { LEAD ONBOARDED DISCOVERY SHORTLISTING COUNSELLING_BOOKED COUNSELLING_DONE
  SHORTLIST_FINALISED PAYMENT_DONE APPLICATION_STARTED APPLICATION_SUBMITTED DOCUMENTS VISA DROPPED }
enum LeadQuality { HOT WARM COLD COMMITTED }

// ---------- Catalog ----------
model University { id String @id @default(cuid())  name String  country String  rankTier Int
  courses Course[] }
model Course { id String @id @default(cuid())  name String  universityId String
  university University @relation(fields:[universityId],references:[id])  feeLpa Int }

// ---------- Behavioural signals (each mirrors a real Leap entity) ----------
model ShortlistCollege { id String @id @default(cuid())  studentId String  courseId String
  status String  addedAt DateTime  student Student @relation(fields:[studentId],references:[id]) }
model LikedCourse { id String @id @default(cuid())  studentId String  courseId String  isLiked Boolean
  at DateTime  student Student @relation(fields:[studentId],references:[id]) }
model ShortlistFeedback { id String @id @default(cuid())  studentId String  isAppStart Boolean
  studyAbroadPlans String  needMoreOptionsReason String?  at DateTime
  student Student @relation(fields:[studentId],references:[id]) }
model AppointmentEvent { id String @id @default(cuid())  studentId String  type String         // SHORTLIST_DISCUSSION / FINANCIAL / WELCOME
  booked Boolean  attended Boolean  at DateTime  student Student @relation(fields:[studentId],references:[id]) }
model Milestone { id String @id @default(cuid())  studentId String  type String  status String
  at DateTime  student Student @relation(fields:[studentId],references:[id]) }
model PaymentOrder { id String @id @default(cuid())  studentId String  type String              // PRIORITY_PASS / COUNSELLING_FEE
  status String  amount Int  at DateTime  student Student @relation(fields:[studentId],references:[id]) }
model EducationFinancing { id String @id @default(cuid())  studentId String  financeStatus String
  leapSupportNeeded Boolean  at DateTime  student Student @relation(fields:[studentId],references:[id]) }
model StudentDocument { id String @id @default(cuid())  studentId String  docType String          // SOP / LOR / MARKSHEET / PASSPORT
  status String  at DateTime  student Student @relation(fields:[studentId],references:[id]) }
model ScholarshipApplication { id String @id @default(cuid())  studentId String  status String
  at DateTime  student Student @relation(fields:[studentId],references:[id]) }
model ConversationSummary { id String @id @default(cuid())  studentId String  channel String       // CALL / WHATSAPP
  summary String  riskLevel String?  inferredConcern String?  at DateTime                          // Gangajal-shaped (future signal, mocked now)
  student Student @relation(fields:[studentId],references:[id]) }

// ---------- Normalized event log (the engine's primary input) ----------
model BehaviourEvent { id String @id @default(cuid())  studentId String  type String  weight Float
  payload Json  at DateTime  student Student @relation(fields:[studentId],references:[id])
  @@index([studentId, at]) }

// ---------- Decision snapshot (computed per student per "day") ----------
model Decision {
  id String @id @default(cuid())  studentId String  forDate DateTime
  readiness Int                                   // 0-100 (deterministic)
  readinessBand String                            // HOT / WARM / COOL / AT_RISK
  contributions Json                              // per-signal score breakdown (explainability)
  primaryBlocker String  blockerEvidence String
  recommendedOwner String  recommendedChannel String
  talkingPoints String[]  nextBestAction String  whatsappDraft String
  expectedMilestone String  reasoning String  confidence Int
  model String                                    // claude-opus-4-8
  student Student @relation(fields:[studentId],references:[id])
  @@unique([studentId, forDate])
}

// ---------- Learning loop ----------
model Outcome {
  id String @id @default(cuid())  studentId String  counsellorId String  decisionId String?
  type OutcomeType  note String?  at DateTime
  student Student @relation(fields:[studentId],references:[id])
  counsellor Counsellor @relation(fields:[counsellorId],references:[id])
}
enum OutcomeType { CONNECTED_POSITIVE CONNECTED_NEUTRAL NO_ANSWER NOT_INTERESTED
  BLOCKER_CONFIRMED BLOCKER_WRONG APPLICATION_STARTED MEETING_BOOKED ESCALATED }

model SignalWeight { id String @id @default(cuid())  signal String @unique  weight Float
  updatedAt DateTime }                           // tunable weights → learning loop adjusts these

model DailyBrief { id String @id @default(cuid())  counsellorId String  forDate DateTime
  totalInteracted Int  flaggedCount Int  generatedAt DateTime  @@unique([counsellorId, forDate]) }

model LlmInteraction { id String @id @default(cuid())  studentId String?  kind String
  request Json  response Json  model String  latencyMs Int  at DateTime }   // synapse-style observability
```

---

## 5. Complete Entity Relationship Diagram

```mermaid
erDiagram
  MANAGER ||--o{ COUNSELLOR : manages
  COUNSELLOR ||--o{ STUDENT : owns
  COUNSELLOR ||--o{ OUTCOME : records
  STUDENT ||--o{ SHORTLISTCOLLEGE : has
  STUDENT ||--o{ LIKEDCOURSE : has
  STUDENT ||--o{ SHORTLISTFEEDBACK : has
  STUDENT ||--o{ APPOINTMENTEVENT : has
  STUDENT ||--o{ MILESTONE : has
  STUDENT ||--o{ PAYMENTORDER : has
  STUDENT ||--o{ EDUCATIONFINANCING : has
  STUDENT ||--o{ STUDENTDOCUMENT : has
  STUDENT ||--o{ SCHOLARSHIPAPPLICATION : has
  STUDENT ||--o{ CONVERSATIONSUMMARY : has
  STUDENT ||--o{ BEHAVIOUREVENT : emits
  STUDENT ||--o{ DECISION : "scored into"
  STUDENT ||--o{ OUTCOME : "receives"
  UNIVERSITY ||--o{ COURSE : offers
  COURSE ||--o{ SHORTLISTCOLLEGE : "referenced by"
  COURSE ||--o{ LIKEDCOURSE : "referenced by"
  DECISION ||--o{ OUTCOME : "may close"
  SIGNALWEIGHT }o--|| DECISION : "parameterises"
  COUNSELLOR ||--o{ DAILYBRIEF : "gets daily"
```

**Cardinality summary:** 1 Manager → many Counsellors → many Students. Each Student is the hub: one-to-many to every behavioural-signal table, to `Decision` (one per day), and to `Outcome`. `Decision` is the materialised join of all signals + engine + LLM. `SignalWeight` is a small global table the learning loop mutates.

---

## 6. Mock Dataset Design

**Scale:** 12–15 students · 3 counsellors (incl. 1 finance counsellor) · 1 manager · ~20 universities / ~40 courses · ~30 days of behaviour history per student.

Each student is a **distinct story** with an expected decision outcome (so the demo is legible). Archetype → expected engine output:

| # | Archetype | Stage | Expected readiness | Expected primary blocker | Owner | Channel | Expected NBA |
|---|---|---|---|---|---|---|---|
| 1 | High intent, ready to apply | SHORTLIST_FINALISED | 88 HOT | None — needs a push | Counsellor | Call | "Start application today; pre-fill from shortlist" |
| 2 | Financial concern | COUNSELLING_DONE | 71 WARM | ROI / affordability | **Finance counsellor** | Call | "Pre-qualify loan; send EMI explainer" |
| 3 | Parents not convinced | SHORTLISTING | 54 COOL | Family conviction | Counsellor | Call (+ parent) | "Schedule a parent counselling call" |
| 4 | Document pending (SOP) | PAYMENT_DONE | 76 WARM | SOP/LOR missing | Counsellor | WhatsApp | "Send SOP checklist + 1-tap doc request" |
| 5 | Low engagement / ghosting | COUNSELLING_BOOKED | 33 AT_RISK | Disengagement | AI call → Counsellor | AI call | "FOMO AI call to re-book; then human follow-up" |
| 6 | Second-counselling drop-off | COUNSELLING_DONE | 41 AT_RISK | Lost momentum | Counsellor | Call | "Re-engage with revised shortlist" |
| 7 | Application abandoned | APPLICATION_STARTED | 62 WARM | Stuck mid-application | Counsellor | Call | "Unblock application; identify the stuck step" |
| 8 | Visa/post-offer anxiety | DOCUMENTS | 80 WARM | Visa uncertainty | Counsellor | Call | "Reassure on visa timeline; next doc" |
| 9 | Needs more options | SHORTLISTING | 58 COOL | Course/country fit | Counsellor | WhatsApp | "Serve similar-course shortlist variant" |
| 10 | Scholarship-seeker | SHORTLISTING | 49 COOL | Affordability | Counsellor | WhatsApp | "Share matched scholarships; book ROI call" |
| 11 | Ghosted after payment | PAYMENT_DONE | 67 WARM | Post-purchase silence | Counsellor | Call | "Welcome-back call; momentum nudge" |
| 12 | Hot but undecided country | DISCOVERY | 60 WARM | Country selection | Counsellor | Call | "Country comparison talking points" |
| 13 | Mock-heavy, app-shy (IELTS) | ONBOARDED | 38 AT_RISK | TOFU, not converted | AI call | WhatsApp | "Bridge test-prep → counselling" |
| 14 | Re-engaged after drop | SHORTLISTING | 64 WARM | Re-warming | Counsellor | Call | "Capitalise on renewed activity" |
| 15 | Committed, fast mover | APPLICATION_STARTED | 91 HOT | None | Counsellor | Call | "Push to submit; collect final docs" |

Realism rules: behaviour timelines must look like the **real Scholar journey** (login → onboard → discover → shortlist/like → book → attend → pay → app-start), with the drop-off injected at the archetype's stage. `ConversationSummary` rows carry Gangajal-style `riskLevel`/`inferredConcern` so the "future Gangajal signal" story is concrete.

---

## 7. Student Journey Simulator

`packages/simulator/journey.ts` — a **deterministic, seeded** stage-machine that, given `(archetype, seed)`, emits a realistic time-ordered journey ending at the archetype's drop-off stage.

- **Seeded RNG** (e.g. `seedrandom`) → identical world every run → the demo is reproducible. (Note: `Math.random()`/`Date.now()` are *fine in the build*; the determinism requirement is about the *seed*, and a fixed `TODAY` constant.)
- **Fixed clock:** a single `TODAY = 2026-06-26` constant; "yesterday" = `TODAY − 1d`. The brief scans "yesterday's" events.
- **Stage transitions** carry realistic dwell times; each transition writes a `Milestone` + the relevant signal row + a normalized `BehaviourEvent`.
- **Archetype overlays** inject the story: e.g. *financial concern* → `EducationFinancing{leapSupportNeeded:true}` + a `ConversationSummary{inferredConcern:"ROI"}`; *document pending* → `StudentDocument{status:"PENDING"}` for SOP.
- Output is **idempotent** per seed so `pnpm seed` can be re-run safely.

---

## 8. Behaviour Event Simulator

`packages/simulator/events.ts` — translates the journey into the **normalized `BehaviourEvent` log** that the engine reads, plus a **live-injection mode** for the demo.

- **Event taxonomy** (mirrors Leap's analytics): `COURSE_LIKED`, `COLLEGE_SHORTLISTED`, `SHORTLIST_FEEDBACK`, `OFFICE_HR_BOOKED`, `OFFICE_HR_ATTENDED`, `SECOND_CALL_BOOKED`, `PAYMENT_DONE`, `PRIORITY_PASS_PURCHASED`, `APPLICATION_STARTED`, `DOC_UPLOADED`, `FINANCING_INTEREST`, `DROP_OFF`, `WHATSAPP_REPLY`.
- Each event carries a **weight** (its contribution toward "will start an application") and a timestamp; the engine recency-decays them.
- **Live tick / inject** (`POST /api/simulate/inject`): during the demo, fire a new `COLLEGE_SHORTLISTED` for a student → recompute → **watch the readiness score move live**. This is the "wow" moment.
- **Yesterday window:** the brief reads events in `[TODAY-1d, TODAY)` to count "students who interacted yesterday" and flag those needing attention.

---

## 9. AI Decision Engine

`packages/engine/` — **pure, I/O-free, unit-tested** functions. This is the credibility core; mirrors flyer's `CriticalityScoreCalculator` + `PriorityActionFacadeCsp` shape.

**(A) Readiness Score — `scoring.ts`** (transparent weighted sum, coerced 0–100):
```
readiness = clamp(0, 100, Σ_signal ( weight[signal] × recencyDecay(age) × normalize(value) ))
```
- Signal weights seeded from the research's strength ranking (stage/stageRank ≈ 10, payment ≈ 9, shortlist-feedback `is_app_start` ≈ 9, booking/attendance ≈ 9, college-shortlist ≈ 8, course-like ≈ 8, docs ≈ 8, financing ≈ 7, …).
- Returns `{ readiness, band, contributions[] }` where `contributions` is the **per-signal breakdown** rendered in the UI ("Counselling stage +22, Paid priority pass +14, No app start −10…"). Explainability is non-negotiable.
- Bands: `HOT ≥ 80`, `WARM 60–79`, `COOL 40–59`, `AT_RISK < 40`.

**(B) Primary-blocker inference — `blockers.ts`** (rules over concern signals, only the HIGH/MED-confidence concerns from the research):
- `application_blocker` enum → financial / family / course-fit / docs / disengagement / country.
- `ShortlistFeedback.studyAbroadPlans ∈ {NEEDS_TIME, ON_PAUSE}` → "needs time".
- `EducationFinancing.leapSupportNeeded` → ROI/financial.
- Pending SOP/LOR docs → document blocker.
- Missed vs attended appointments + `DROP_OFF` → disengagement.
- Produces a **candidate** blocker + evidence; the LLM confirms/refines (never invents one outside this set).

**(C) NBA candidates — `nba.ts`:** maps `(stage, band, blocker)` → a small set of candidate actions; the LLM selects + personalises the winner.

**(D) Owner + Channel routing — `routing.ts`:** heuristics — financial blocker → **finance counsellor + call**; disengagement + low readiness → **AI call** (re-engage) then human; high readiness → **human counsellor + call**; doc/course-fit → **WhatsApp**. LLM may override with justification.

**(E) Confidence:** function of signal density × recency × blocker clarity, blended with the LLM's self-rated confidence; surfaced as 0–100.

---

## 10. AI Prompt Interface

`packages/llm/` — a **synapse-style provider-agnostic gateway** with Claude primary.

**Contract:** one call, `reason(context) → DecisionReasoning`.

```ts
// packages/llm/schema.ts  (Zod → structured output + FE types)
export const DecisionReasoning = z.object({
  primaryBlocker:    z.string(),
  blockerEvidence:   z.string(),
  recommendedOwner:  z.enum(["COUNSELLOR","FINANCE_COUNSELLOR","AI_AGENT"]),
  recommendedChannel:z.enum(["CALL","WHATSAPP","AI_CALL","EMAIL"]),
  talkingPoints:     z.array(z.string()).min(3).max(5),
  nextBestAction:    z.string(),
  whatsappDraft:     z.string(),
  expectedMilestone: z.string(),
  reasoning:         z.string(),   // 2–3 sentence "why", grounded in the contributions
  confidence:        z.number().int().min(0).max(100),
});
```

```ts
// packages/llm/gateway.ts  (TypeScript, @anthropic-ai/sdk)
const res = await client.messages.parse({
  model: "claude-opus-4-8",                          // default; sonnet-4-6 is a config swap
  max_tokens: 2000,
  thinking: { type: "adaptive" },                    // depth via effort, NOT budget_tokens
  output_config: {
    effort: "medium",                                // low/medium → tighter, faster, reproducible
    format: zodOutputFormat(DecisionReasoning),      // SDK validates + retries on mismatch
  },
  system: [{ type: "text", text: SYSTEM_PROMPT,      // frozen rubric + honesty guardrails
             cache_control: { type: "ephemeral" } }],// cached → 15-student brief shares prefix
  messages: [{ role: "user", content: JSON.stringify(decisionContext) }],
});
// res.parsed_output is the validated DecisionReasoning
```

- **`decisionContext`** = the research's PART-6 payload (only fields that exist): stage+rank, leadQuality (context), applicationBlocker, shortlisted colleges, liked courses, shortlistFeedback, appointments, milestones, payments, financing, docs, scholarship, recent conversation summaries, **the computed readiness + contributions**, and **previous outcomes** (learning loop).
- **System prompt** encodes: the role ("Leap's decision-intelligence reasoning layer"), the honesty guardrails (no admit-chance, no comparison, blocker must come from the allowed set), and the output discipline. It is **frozen and cached** — no timestamps/IDs in it (cache-safe).
- **Determinism without temperature:** opus-4-8 rejects `temperature`. We rely on Zod constraint + cached frozen prompt + `effort: low/medium`. Documented explicitly so nobody adds `temperature` and gets a 400.
- **Streaming variant** (`reasonStream`) uses `client.messages.stream()` for the Student-Detail "regenerate" button.
- **Every call logged** to `LlmInteraction` (synapse `log-interaction-details` parity).

---

## 11. API Contracts

REST, all DTOs Zod-validated from `packages/shared`. Naming echoes Leap where natural (`intent/{id}` → here `decision`).

| Method · Path | Purpose | Returns |
|---|---|---|
| `POST /auth/login` | seeded role login | session cookie + `{role, id}` |
| `GET /brief/:counsellorId?date=` | Daily Action Brief | `{counsellor, totalInteracted, flaggedCount, queue:[DecisionSummary]}` |
| `GET /students/:id` | full detail | `{profile, timeline[], journey, signals, decision}` |
| `GET /students/:id/decision?date=` | fetch (or compute) decision snapshot | `Decision` |
| `POST /students/:id/decision/recompute` | recompute (engine + LLM) | `Decision` (streamable) |
| `POST /students/:id/outcome` | record outcome → learning loop | `{outcome, updatedDecision}` |
| `GET /manager/overview?date=` | team aggregates | `{readinessDistribution, blockerBreakdown, counsellorLoad, conversionLift}` |
| `POST /brief/:counsellorId/generate` | (re)generate the morning brief | `DailyBrief` |
| `POST /simulate/advance-day` | roll the clock one day (learning-loop demo) | `{newDate}` |
| `POST /simulate/inject` | inject a live behaviour event | `{event, updatedDecision}` |

`DecisionSummary` (queue row) = `{studentId, name, readiness, band, primaryBlocker, recommendedChannel, nextBestAction, confidence}`.

---

## 12–17. Frontend Screens

**Common shell:** left nav (Brief · Workspace · Manager*), top bar with counsellor name + date, shadcn cards/tables, readiness rendered as a colour-banded gauge. Density and tone = Leap internal tool. Mirrors scholar-portal's `AiroCallDetails`/`CoPilotV3` card pattern (an AI-output panel with Score / Why / Next-best-action).

### 12. Daily Action Brief (`/brief`) — the hero screen
- Header: **"Good morning, Priya."** · "Yesterday, **186** students interacted. AI flagged **11** needing attention today."
- A **ranked queue** of `DecisionSummary` cards (by readiness × opportunity), each showing: name, readiness gauge, primary blocker chip, recommended channel icon, one-line NBA, confidence. Click → Student Detail.
- "Start working" CTA enters the Counsellor Workspace work-through flow.

### 13. Student Detail (`/students/[id]`) — the decision card
Layout: left = **Timeline / Behaviour / Journey / Current stage**; right = the **Decision Card**:
- **Readiness gauge** + band + **contribution breakdown** ("why this number").
- **Primary blocker** + evidence quote.
- **Recommended owner** + **recommended channel**.
- **Talking points** (3–5).
- **Next best action** + **WhatsApp draft** (copyable) + **expected milestone**.
- **Reasoning** (LLM "why") + **confidence**.
- **Outcome capture** (record outcome + optional note) · **Previous outcomes** · **Future recommendation** (what tomorrow's brief will likely say).
- "Regenerate reasoning" → streams from Claude live.

### 14. Counsellor Workspace (`/workspace`)
- The queue with filters (band, blocker, channel) and a **work-through mode**: open top student → act → record outcome → auto-advance to next. Models "the counsellor starts work from this AI-generated queue."

### 15. Manager Workspace (`/manager`)
- Team overview: readiness distribution (histogram), blocker breakdown (bar), counsellor load/capacity, and a **conversion-lift** panel (likes→applications trend) framing the business case. Read-only.

### 16. Dashboard
- The Daily Action Brief *is* the counsellor dashboard; the Manager Workspace is the manager dashboard. No separate generic dashboard (avoids "another dashboard").

### 17. (covered above)

---

## 18. Learning Loop

After an interaction the counsellor records an `Outcome` (+ optional note). Effects:
1. **Immediate:** the outcome becomes a new `BehaviourEvent` + feeds the next `reason()` call as "previous outcomes" context → that student's decision is recomputed.
2. **Aggregate (honest, rule-based):** outcomes nudge global `SignalWeight`s — e.g. repeated `BLOCKER_CONFIRMED` for financial-concern students slightly raises the financing-signal weight; `BLOCKER_WRONG` lowers it. **No trained model** — transparent weight adjustment, matching the research's honesty guardrail.
3. **Demonstrable:** `POST /simulate/advance-day` rolls the clock; the brief regenerates and visibly reflects yesterday's outcomes ("Better recommendation tomorrow"). Show a before/after on one student.

Future (named, not built): ingest Gangajal conversation-risk as a real signal; train a propensity model on accumulated outcomes.

---

## 19. Future Gangajal Integration

Roadmap, with the **seam built now**:
- A `GangajalSignalAdapter` interface in `packages/engine` maps Gangajal's `dwh_leap_ls_conversation_risk_log` shape (`overall_risk`, `qualitative_alerts.llm_reasoning`, `risk_owner`) → our decision inputs (blocker candidate + a risk contribution to readiness).
- In the demo, `ConversationSummary` rows are already shaped like Gangajal output (`riskLevel`, `inferredConcern`), so the adapter has realistic data to consume — proving the integration without touching Gangajal.
- Positioning: **"the prescriptive front-end to Leap's existing diagnostics"** — we consume Gangajal/flyer/Airo signals rather than rebuild them.

---

## 20. Demo Script (~4 minutes)

1. **(0:00) The leak.** "4 of 5 students who like a college never apply. Measured. That's revenue we already paid CAC to earn."
2. **(0:30) Good morning, Priya.** Open the Daily Action Brief: 186 interacted, 11 flagged, ranked queue. "The counsellor starts her day from an AI-decided queue — not a CRM list."
3. **(1:15) Open the financial-concern student.** Walk the Decision Card top to bottom: readiness 71 with the **contribution breakdown** (why), **blocker = ROI**, **owner = finance counsellor**, **channel = call**, talking points, NBA + WhatsApp draft, confidence. "This isn't a chatbot — it decides *who, when, how, what*, before the call."
4. **(2:15) Live move.** Inject a `COLLEGE_SHORTLISTED` event for a cool student → readiness jumps, blocker updates. "Real-time decision intelligence."
5. **(2:45) Learning loop.** Record an outcome (`BLOCKER_CONFIRMED`) → advance a day → the brief reflects it. "It gets smarter tomorrow."
6. **(3:15) Manager view.** Team readiness distribution + conversion-lift. "Same CAC, more conversion, more counsellor leverage."
7. **(3:45) The ask.** "We already do this for agents in GeeBee. We don't for students. *Why are we not already doing this?*"

---

## 21. Development Roadmap (phases)

| Phase | Outcome |
|---|---|
| **P0 Scaffold** | Monorepo, Postgres via Docker, Prisma schema, Nest + Next skeletons, shared Zod, LLM gateway stub |
| **P1 Data world** | Archetypes + journey + event simulator + seed → realistic DB |
| **P2 Engine** | `scoring`/`blockers`/`nba`/`routing` pure functions + Vitest |
| **P3 Reasoning** | Claude gateway live, structured output, prompt cache, `LlmInteraction` logging, pre-warm seeded students |
| **P4 Brief + Detail** | Daily Action Brief + Student Detail decision card (hero path) |
| **P5 Outcome + Learning loop** | Outcome capture, re-score, weight nudge, advance-day |
| **P6 Workspace + Manager + polish** | Work-through, manager view, live-inject, demo dress rehearsal |

## 22. Build Order (dependency-correct)

1. Monorepo + tooling + `docker-compose` Postgres → `pnpm db:push`
2. `packages/shared` (enums, Zod DTOs) + `packages/db` (Prisma client)
3. `packages/simulator` (archetypes → journey → events) + `seed.ts` → seeded world
4. `packages/engine` (scoring → blockers → nba → routing) + tests
5. `packages/llm` (gateway + schema + frozen prompt) + pre-warm script
6. `apps/api` modules: students → signals → decisions → brief → outcomes → manager
7. `apps/web`: shell → Brief → Student Detail → Workspace → Manager
8. Live-inject + advance-day + demo polish + rehearsal

## 23. Time Estimates (one hackathon day, ~10–12h, solo + AI-assisted)

| Phase | Est. |
|---|---|
| P0 Scaffold | 1.0h |
| P1 Data world | 1.5h |
| P2 Engine | 1.5h |
| P3 Reasoning | 1.5h |
| P4 Brief + Detail | 2.0h |
| P5 Outcome + Learning | 1.0h |
| P6 Workspace + Manager + polish | 2.0h |
| Buffer / rehearsal | 1.0h |
| **Total** | **~11.5h** |

Hero path (P0–P4) is demoable by ~hour 7.5; everything after is depth + polish.

## 24. Risks & Mitigations

| Risk | Mitigation |
|---|---|
| **Live LLM dependency** (you chose no offline fallback) | Pre-generate + **cache** reasoning for all seeded students at seed time, so the brief renders instantly and a mid-demo network blip just re-reads the cached `Decision`. This is a *resilience* measure (a snapshot table), not a separate fallback code path — fully consistent with "always Claude." Add SDK retries (default 2) + a 30s timeout. |
| **LLM non-determinism on stage** | Zod-constrained output + frozen cached prompt + `effort: low/medium`; the *score* (the headline number) is deterministic code, so the key visual never wavers. |
| **Scope creep across 4 surfaces** | Hero path (Brief → Detail → Outcome) first and bulletproof; Manager + Workspace are additive. |
| **Postgres setup friction** | `docker-compose up -d postgres`; Prisma `db push` (no migration ceremony); fallback to a hosted Neon URL if Docker is unavailable. |
| **Credibility attack ("this is Gangajal/flyer")** | Lead with the adversarial framing: prospective + prescriptive + journey-wide + unified, on B2C — the verified gap. Never show a fake admit score or comparison. |
| **Time** | AI-assisted codegen + the pure-function engine being trivially testable keeps P2 fast. |

## 25. Fallback Plan if No AI API Is Available

**Your directive: the demo always uses the live Claude API — no fallback path.** Honored. The blueprint defaults every reasoning call to `claude-opus-4-8`.

Responsible-CTO note (respecting that choice):
- The **only** resilience measure I recommend keeping is **pre-warming + caching** the seeded students' `Decision` rows at seed time (Section 24). This is not an alternate reasoning engine — it's the same Claude output, persisted. If the network hiccups *during* the live demo, the already-computed cards still render. The "Regenerate reasoning" button is what makes the live call on stage.
- **For production (post-hackathon), not the demo:** the gateway's provider-agnostic shape means a future fallback (OpenAI via the same `reason()` interface, then a deterministic templated reasoning from the engine's rule outputs) is a config change, not a rewrite. We design the seam; we do not build or wire a fallback for the demo.

---

## Approval Gate

**No code will be written until you approve this blueprint.** Open questions for your sign-off:
1. Approve the **TS monorepo + NestJS + Next.js + Postgres/Prisma + Claude gateway** stack as specified?
2. Approve **`claude-opus-4-8` as default** reasoning model (with `claude-sonnet-4-6` as a one-line cost/latency swap if brief generation feels slow)?
3. Approve the **15 student archetypes** and the **hero-path-first** build order?
4. Any change to scope (e.g., drop Manager view, or add the live-inject "wow" moment as P4 instead of P6)?

On approval, I begin at **Build Order step 1**.
