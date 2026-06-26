# Scholar Decision Intelligence — Low-Level Design (LLD) & Implementation Roadmap · **v2**

> **Authoritative engineering document.** Supersedes the stack sections of `TECHNICAL_BLUEPRINT.md` and its counsellor-first demo flow.
> **Stack (locked):** Frontend = Next.js 14 · React · Tailwind · shadcn/ui · TypeScript. Backend = **Java 21 · Spring Boot · Spring Data JPA · Hibernate · PostgreSQL**. AI = **Claude `claude-opus-4-8`, live responses only** (no mocked reasoning) — deterministic Decision Engine + Claude Reasoning Layer.
> **v2 refinement:** the product is now a **closed-loop ecosystem** that begins on the **Student side**. A single persistent **AI Advisor** on the Explore/Shortlist page understands the student's whole journey, turns the conversation into behavioural signals, and feeds the Decision Engine — which then arms the Counsellor (AI Meeting Prep + Decision Intelligence) and the Manager (opportunity view). One student interaction powers the entire system.
> **Nature:** Standalone AI-hackathon product. NOT a production Leap service; NOT integrated with any production DB/repo. Existing repos (main-module, scholar-portal, Gangajal, flyer, synapse) are **architectural references only**.
> **Optimise for:** easy to explain to judges · easy to demo · clean, production-quality code · fast implementation. NOT enterprise complexity.

---

## v2 — What changed vs v1 (orientation)

| Area | v1 | v2 |
|---|---|---|
| Entry point | Counsellor Daily Brief | **Student Explore + AI Advisor** (demo starts here) |
| AI tasks | 1 (decision `reason`) | **3** through one gateway: `advisorTurn` (student) · `reason` (decision) · `prepareMeeting` (counsellor) |
| Conversation | Gangajal-shaped mock (`ConversationSummary`) | **Live `ChatConversation` + `ChatMessage`**; advisor turn auto-extracts **conversation signals** |
| Engine inputs | typed funnel signals | typed funnel signals **+ conversation signals + exploration signals** (engine *structure* unchanged) |
| Counsellor detail | Decision Card | Decision Card **+ AI Meeting Preparation** |
| Manager | analytics | **opportunity-first** view |
| Entities | 18 | **21** (+`ChatConversation`, `ChatMessage`, `StudentInsight`) |
| Demo flow | counsellor → manager | **student → counsellor → manager** (the hand-off is the hero moment) |

Everything else (Spring layering, deterministic-score-then-Claude-reasoning, JWT auth, Postgres/JPA, learning loop) is unchanged.

---

# PHASE 1 — FINAL SYSTEM DESIGN (Spring Boot)

## 1. Complete System Architecture

The ecosystem is a loop. The **Decision Engine is deterministic Java**; the **Claude Gateway** runs three live tasks; the headline 0–100 readiness is always engine-computed.

```
   ┌──────────── STUDENT APP (Next.js) ────────────┐        ┌──── COUNSELLOR (Next.js) ────┐   ┌── MANAGER ──┐
   │ /explore  filters · view · like · shortlist ·  │        │ /brief  ranked queue          │   │ /manager    │
   │           compare · remove                     │        │ /students/[id]                │   │ opportunity │
   │ ┌── AI ADVISOR (one persistent conversation) ─┐│        │  • AI Meeting Preparation ★    │   │ -first view │
   │ │ domain-gated · confidence-aware counsellor  ││        │  • Decision Intelligence       │   │             │
   │ │ recommendation · book CTA when appropriate  ││        │  • Outcome capture             │   │             │
   │ └─────────────────────────────────────────────┘│        └──────────────┬────────────────┘   └──────┬──────┘
   └───────────────┬─────────────────────────────────┘                       │                          │
                   │ behaviour (filters/views/likes/…)  + chat turns          │                          │
                   ▼                                                          ▼                          ▼
┌──────────────────────────────────── BACKEND (Spring Boot, Java 21) ───────────────────────────────────────┐
│ CONTROLLER  Auth · StudentExplore · Advisor(Chat) · Booking · Brief · Student · Decision · Outcome ·        │
│             MeetingPrep · Manager · Simulation                                                              │
│ SERVICE     AuthService · StudentExploreService · AdvisorService ◆ · BookingService · BriefService ·       │
│             StudentService · DecisionService ★ · MeetingPrepService ◆ · OutcomeService ·                   │
│             LearningLoopService · ManagerService · SimulationService                                       │
│                                                                                                            │
│   ┌── AdvisorService.turn(conv, msg) ──────────────┐   ┌── DecisionService (the heart) ──────────────────┐ │
│   │ build chat history + StudentInsight + catalog  │   │ 1 build DecisionContext (typed + conversation +  │ │
│   │ → ClaudeGateway.advisorTurn → AdvisorTurnResult │   │   exploration signals + previousOutcomes)        │ │
│   │   {reply, answerConfidence, recommendCounsellor,│   │ 2 DecisionEngine.evaluate(ctx) → Deterministic   │ │
│   │    recommendationStrength, signals}            │   │   (PURE: score, band, contributions, candidates) │ │
│   │ → persist ChatMessage + update StudentInsight  │   │ 3 ClaudeGateway.reason(ctx, det)→DecisionReasoning│ │
│   │   (conversation signals)                       │   │ 4 persist Decision snapshot                       │ │
│   └────────────────────────────────────────────────┘   └──────────────────────────────────────────────────┘ │
│                                                                                                            │
│  ENGINE (pure, unit-tested)            LLM — ClaudeGateway (one synapse-style choke point, 3 tasks):       │
│  ReadinessScorer · BlockerInferencer   • advisorTurn(...)   → AdvisorTurnResult  (reply + signals)         │
│  · NbaCandidateGenerator ·             • reason(...)        → DecisionReasoning  (decision)                │
│  OwnerChannelRouter · ConfidenceCalc   • prepareMeeting(...)→ MeetingPrep        (counsellor briefing)     │
│  · DecisionEngine                      AnthropicClaudeGateway (anthropic-java, opus-4-8, structured,       │
│                                        prompt-cached, all calls logged → LlmInteraction)                  │
│  REPOSITORY (Spring Data JPA) → ENTITY (JPA/Hibernate) → PostgreSQL                                        │
│  SEED  Simulator (fixed seed) → DataSeeder → world + REAL Claude pre-warm (extract+decision+meetingprep)  │
│  CLOCK DemoClock (mutable "today" = 2026-06-26; advance-day mutates it)                                    │
└────────────────────────────────────────────────────────────────────────────────────────────────────────────┘
                                          │ JDBC
                               ┌──────────▼──────────┐
                               │   PostgreSQL 16     │
                               └─────────────────────┘
```

The loop: **Student explores + chats → behaviour + conversation signals → Decision Engine + Claude → Counsellor (Meeting Prep + Decision) acts → Outcome → Learning Loop → better tomorrow → Manager sees opportunity.** ◆ = new in v2. ★ = unchanged heart.

---

## 2. Component Diagram

```mermaid
flowchart TB
  subgraph STU[Student App · Next.js]
    EX[Explore/Shortlist page]
    ADV[AI Advisor panel - persistent chat]
    BK[Book Counsellor CTA]
    EX-->ADV
    ADV-->BK
  end
  subgraph CNS[Counsellor · Next.js]
    BRF[Daily Brief]
    SD[Student Detail: Decision + AI Meeting Prep]
  end
  subgraph MGR[Manager · Next.js]
    OPP[Opportunity view]
  end

  subgraph BE[Backend · Spring Boot]
    direction TB
    CTL[Controllers]
    SEC[JwtAuthFilter / SecurityConfig - STUDENT/COUNSELLOR/MANAGER]
    ADVS[AdvisorService]
    EXS[StudentExploreService]
    BKS[BookingService]
    DS[DecisionService ★]
    MPS[MeetingPrepService]
    ENG[DecisionEngine - pure]
    GW[ClaudeGateway - advisorTurn / reason / prepareMeeting]
    REPO[JPA Repositories]
    ENT[(JPA Entities)]
    SEED[Simulator + DataSeeder]
    ADVS-->GW
    ADVS-->REPO
    EXS-->REPO
    BKS-->REPO
    DS-->ENG
    DS-->GW
    DS-->REPO
    MPS-->GW
    MPS-->REPO
    CTL-->ADVS & EXS & BKS & DS & MPS
    SEED-->DS & MPS & REPO
    REPO-->ENT
  end

  ADV-- chat turn -->SEC-->CTL
  EX-- view/like/compare/remove/filter -->SEC
  BK-- book -->SEC
  BRF & SD & OPP --> SEC
  GW-- HTTPS -->ANTH[(Anthropic API · claude-opus-4-8)]
  ENT-->PG[(PostgreSQL)]
```

---

## 3. Sequence Diagrams

**3.1 Student AI Advisor turn** (one Claude call → reply + live conversation signals)
```mermaid
sequenceDiagram
  participant FE as Student App
  participant AC as AdvisorController
  participant AS as AdvisorService
  participant GW as ClaudeGateway
  participant CL as Anthropic API
  participant SI as StudentInsight
  FE->>AC: POST /api/advisor/{conversationId}/message {text}
  AC->>AS: turn(convId, text)
  AS->>AS: load history + StudentInsight (journey/filters/views/likes) + relevant universities
  AS->>GW: advisorTurn(context)
  GW->>CL: messages.create (opus-4-8, structured AdvisorTurnResult, cached system)
  Note over CL: domain-gated · confidence-aware · refuses off-domain
  CL-->>GW: {reply, answerConfidence, recommendCounsellor, recommendationStrength, signals}
  GW-->>AS: AdvisorTurnResult (+ log LlmInteraction)
  AS->>SI: upsert conversation signals (financial/visa/ROI/placement concern, prefs, trust/confidence/engagement, summary)
  AS->>AS: append USER + ASSISTANT ChatMessage
  AS-->>AC: {reply, recommendCounsellor, recommendationStrength}
  AC-->>FE: 200 → render reply; show "Book a counsellor" CTA iff strength != NONE
```

**3.2 Book counsellor → the hand-off** (the centerpiece)
```mermaid
sequenceDiagram
  participant FE as Student App
  participant BC as BookingController
  participant BKS as BookingService
  participant DS as DecisionService
  participant MPS as MeetingPrepService
  FE->>BC: POST /api/booking {studentId, slot}
  BKS->>BKS: create AppointmentEvent(booked=true) + Milestone
  BKS->>DS: recompute(studentId, today)   // booking + conversation signals → fresh decision
  BKS->>MPS: prepare(studentId)           // AI Meeting Prep from conversation + signals + decision
  DS-->>BKS: Decision (live Claude)
  MPS-->>BKS: MeetingPrep (live Claude)
  BKS-->>BC: {appointment, decision, meetingPrep}
  Note over FE: switch to Counsellor — student already fully prepared
```

**3.3 Counsellor opens student → Decision + AI Meeting Prep**
```mermaid
sequenceDiagram
  participant FE as Counsellor App
  participant SC as StudentController
  participant DS as DecisionService
  participant MPS as MeetingPrepService
  FE->>SC: GET /api/students/{id}
  SC->>DS: getOrComputeDecision(id, today)   // cached snapshot or compute (engine + Claude reason)
  SC->>MPS: getOrPrepare(id)                  // cached MeetingPrep or compute (Claude prepareMeeting)
  DS-->>SC: Decision
  MPS-->>SC: MeetingPrep {summary, goals, concerns, behaviourSummary, questionsAsked,
                          recommendedOpening, thingsNotToRepeat, talkingPoints, nba}
  SC-->>FE: StudentDetailResponse{profile, timeline(incl chat), signals, decision, meetingPrep}
```

**3.4 Record Outcome → Learning Loop** *(unchanged from v1)*
```mermaid
sequenceDiagram
  participant FE as Counsellor App
  participant OS as OutcomeService
  participant DS as DecisionService
  FE->>OS: POST /api/students/{id}/outcome {type, note}
  OS->>OS: save Outcome → nudge SignalWeight (BLOCKER_CONFIRMED→+, BLOCKER_WRONG→-)
  OS->>DS: recompute(id, today)  // previousOutcomes now in context
  DS-->>OS: updated Decision
  OS-->>FE: {outcome, updatedDecision}
```

(3.5 live-inject demo control from v1 is retained as an optional counsellor-side toggle; the v2 hero is 3.1→3.2→3.3.)

---

## 4. Folder Structure (monorepo)

```
scholar-decision-intelligence/
├─ TECHNICAL_BLUEPRINT.md          ← product/strategy (superseded stack + demo flow → this LLD)
├─ docs/{LOW_LEVEL_DESIGN.md, demo-script.md}
├─ docker-compose.yml              ← PostgreSQL 16
├─ README.md
│
├─ backend/                        ← Spring Boot (Maven), Java 21
│  ├─ pom.xml
│  ├─ src/main/java/com/leap/sdi/  (→ §5)
│  ├─ src/main/resources/
│  │  ├─ application.yml
│  │  └─ prompts/                  ← advisor.txt · decision.txt · meeting-prep.txt (frozen, cached)
│  └─ src/test/java/com/leap/sdi/engine/   ← JUnit on the pure engine
│
└─ frontend/                       ← Next.js 14 (App Router)
   ├─ app/
   │  ├─ layout.tsx  providers.tsx
   │  ├─ login/page.tsx                       ← role-aware (STUDENT / COUNSELLOR / MANAGER)
   │  ├─ explore/page.tsx                      ← STUDENT hero: listing + filters + AI Advisor
   │  ├─ booking/page.tsx                      ← (or modal) book counsellor
   │  ├─ brief/page.tsx                        ← COUNSELLOR home
   │  ├─ students/[id]/page.tsx                ← Decision + AI Meeting Prep
   │  ├─ workspace/page.tsx                    ← (stretch) work-through
   │  └─ manager/page.tsx                      ← opportunity view
   ├─ components/
   │  ├─ student/  UniversityCard, FilterBar, CompareTray, AdvisorPanel, ChatBubble, BookCounsellorCTA
   │  ├─ counsellor/ DecisionCard, ReadinessGauge, ContributionBreakdown, MeetingPrepCard,
   │  │              TalkingPoints, OutcomeForm, Timeline, QueueCard
   │  ├─ manager/ OpportunityList, RevenueOpportunity, ConcernDistribution, CounsellorLoad,
   │  │           DropoffReasons, ExpectedConversion
   │  └─ ui/  (shadcn primitives)
   └─ lib/   (apiClient.ts, queries.ts, auth.tsx, types.ts)
```

---

## 5. Java Package Structure (`com.leap.sdi` — mirrors Leap's `com.outleap.*`)

```
com.leap.sdi
├─ SdiApplication.java
├─ config/   SecurityConfig · AnthropicConfig · JacksonConfig · DemoClock · AsyncConfig(bounded executor)
├─ security/ JwtService · JwtAuthFilter · CurrentUser(role, principalId, name)
├─ common/   enums/{Stage, LeadQuality, Role(STUDENT/COUNSELLOR/FINANCE_COUNSELLOR/MANAGER),
│            OutcomeType, ReadinessBand, BlockerType, Owner, Channel, SignalType,
│            AnswerConfidence, RecommendationStrength, ConcernLevel}
│            · ApiException · GlobalExceptionHandler · Ids
├─ entity/   Manager, Counsellor, Student, University, Course, ShortlistCollege, LikedCourse,
│            ShortlistFeedback, AppointmentEvent, Milestone, PaymentOrder, EducationFinancing,
│            StudentDocument, ChatConversation ◆, ChatMessage ◆, StudentInsight ◆,
│            ConversationSummary, Decision, Outcome, SignalWeight, LlmInteraction   (21)
├─ repository/  Spring Data JPA interfaces (→ §11)
├─ dto/
│  ├─ request/  LoginRequest · AdvisorMessageRequest · ExploreActionRequest · BookingRequest ·
│  │            OutcomeRequest · InjectRequest
│  ├─ response/ ExploreResponse · AdvisorTurnResponse · BriefResponse · DecisionSummary ·
│  │            StudentDetailResponse · DecisionResponse · MeetingPrepResponse ·
│  │            ManagerOpportunityResponse · TimelineItem
│  ├─ engine/   DecisionContext · DeterministicDecision · SignalContribution
│  └─ llm/      AdvisorTurnResult ◆ · ConversationSignals ◆ · DecisionReasoning · MeetingPrep ◆
├─ service/  AuthService · StudentExploreService ◆ · AdvisorService ◆ · BookingService ◆ ·
│            BriefService · StudentService · DecisionService · MeetingPrepService ◆ ·
│            OutcomeService · LearningLoopService · ManagerService · SimulationService
├─ engine/   ReadinessScorer · BlockerInferencer · NbaCandidateGenerator · OwnerChannelRouter ·
│            ConfidenceCalculator · DecisionEngine        (PURE, no I/O)
├─ llm/
│  ├─ ClaudeGateway.java            // advisorTurn · reason · prepareMeeting
│  ├─ AnthropicClaudeGateway.java   // anthropic-java impl; logs LlmInteraction
│  └─ PromptBuilder.java            // loads frozen prompts; assembles per-task user payload
└─ seed/   Archetype(s) · JourneyGenerator · EventEmitter · ConversationScript ◆ · DataSeeder
```

---

## 6. Database ER Diagram

```mermaid
erDiagram
  MANAGER ||--o{ COUNSELLOR : manages
  COUNSELLOR ||--o{ STUDENT : owns
  COUNSELLOR ||--o{ OUTCOME : records
  STUDENT ||--|| STUDENT_INSIGHT : "current state"
  STUDENT ||--o{ CHAT_CONVERSATION : has
  CHAT_CONVERSATION ||--o{ CHAT_MESSAGE : contains
  STUDENT ||--o{ SHORTLIST_COLLEGE : has
  STUDENT ||--o{ LIKED_COURSE : has
  STUDENT ||--o{ SHORTLIST_FEEDBACK : has
  STUDENT ||--o{ APPOINTMENT_EVENT : has
  STUDENT ||--o{ MILESTONE : has
  STUDENT ||--o{ PAYMENT_ORDER : has
  STUDENT ||--o{ EDUCATION_FINANCING : has
  STUDENT ||--o{ STUDENT_DOCUMENT : has
  STUDENT ||--o{ CONVERSATION_SUMMARY : has
  STUDENT ||--o{ DECISION : "scored into"
  STUDENT ||--o{ OUTCOME : receives
  UNIVERSITY ||--o{ COURSE : offers
  COURSE ||--o{ SHORTLIST_COLLEGE : referenced
  COURSE ||--o{ LIKED_COURSE : referenced
  DECISION ||--o{ OUTCOME : "may close"
  STUDENT ||--o{ LLM_INTERACTION : "logged for"
```

`SIGNAL_WEIGHT` + `LLM_INTERACTION` are standalone. **MeetingPrep** is persisted on the `Decision` row (or a sibling 1:1) — see §7. **+3 vs v1:** `ChatConversation`, `ChatMessage`, `StudentInsight`. Still-dropped (v1 Phase 3): `BehaviourEvent` (timeline = computed union; exploration captured in `StudentInsight`), `ScholarshipApplication` (→ `StudentInsight.scholarshipInterest`), `DailyBrief` (computed).

---

## 7. Entity Relationships (JPA mapping notes)

- **Student** is the hub. `@OneToOne` to **StudentInsight** (current live state); `@OneToMany` to typed signals + `ChatConversation`; `@ManyToOne` to `Counsellor`.
- **ChatConversation** is **one continuous conversation per student** (the requirement) — `@OneToMany ChatMessage` ordered by `seq`/`at`. New turns append; context is the full thread.
- **ChatMessage**: `role (USER|ASSISTANT)`, `content`, and on assistant rows the per-turn control (`answerConfidence`, `recommendCounsellor`, `recommendationStrength`).
- **StudentInsight** (singleton per student) holds:
  - *Exploration (behaviour) signals:* `selectedCountry`, `budgetLpa`, `preferredCourse`, `degreeLevel`, `intake`, `filtersApplied`(json), `universitiesViewed`(json), `universitiesCompared`(json), `universitiesRemoved`(json), `timeSpentSec`.
  - *Conversation signals:* `scholarshipInterest`(bool), `financialConcern`/`roiConcern`/`visaConcern`/`placementConcern`/`countryConcern`/`courseFitConcern`(`ConcernLevel` NONE/LOW/MED/HIGH), `countryPreference`, `coursePreference`, `trustLevel`/`confidenceLevel`/`engagementLevel`(0–100), `conversationSummary`(text), `updatedAt`.
- **Decision** holds the deterministic block (score/band/contributions) + Claude `reason` block; **MeetingPrep** stored as JSON columns on `Decision` (or a 1:1 `MeetingPrep` entity) — generated by `prepareMeeting`. One snapshot per `(studentId, forDate)`.
- **ConversationSummary** = the **Gangajal seam** (post-booking call/WhatsApp risk-shaped summaries) — kept for the roadmap story; distinct from the live student-AI `ChatConversation`.
- JSON via `@JdbcTypeCode(SqlTypes.JSON)`; lists either JSON or `@ElementCollection`. Engine load via `StudentRepository.findWithSignalsById` (`@EntityGraph`, incl. `insight` + latest conversation) to avoid N+1.

---

## 8. API Contracts

Base `/api`. Bearer JWT on protected routes; `@Valid` DTOs; errors via `GlobalExceptionHandler`.

| Method · Path | Role | Request | Response |
|---|---|---|---|
| `POST /auth/login` | public | `{email}` (seeded; no password) | `{token, role, userId, name}` |
| **Student** | | | |
| `GET /explore` | STUDENT | `?country&budget&course&degree&intake` (filters) | `ExploreResponse{filters, universities[], shortlist[], compareTray[]}` |
| `POST /explore/action` | STUDENT | `ExploreActionRequest{type: VIEW/LIKE/SHORTLIST/REMOVE/COMPARE/FILTER, payload}` | `{insightUpdated:true}` (updates StudentInsight + typed signal rows) |
| `GET /advisor/conversation` | STUDENT | — | `{conversationId, messages[]}` (the one persistent thread) |
| `POST /advisor/{conversationId}/message` | STUDENT | `AdvisorMessageRequest{text}` | `AdvisorTurnResponse{reply, recommendCounsellor, recommendationStrength}` |
| `POST /booking` | STUDENT | `BookingRequest{slot, type}` | `{appointment, decision, meetingPrep}` (the hand-off) |
| **Counsellor** | | | |
| `GET /brief?date=` | COUNSELLOR | — | `BriefResponse` |
| `GET /students/{id}` | COUNSELLOR | — | `StudentDetailResponse` (incl. `decision` + `meetingPrep`) |
| `POST /students/{id}/decision/recompute` | COUNSELLOR | — | `DecisionResponse` (live) |
| `GET /students/{id}/meeting-prep` | COUNSELLOR | — | `MeetingPrepResponse` |
| `POST /students/{id}/outcome` | COUNSELLOR | `OutcomeRequest{type, note?}` | `{outcome, updatedDecision}` |
| **Manager** | | | |
| `GET /manager/opportunities?date=` | MANAGER | — | `ManagerOpportunityResponse` |
| **Demo** | | | |
| `POST /sim/advance-day` · `POST /sim/inject` | any | — / `InjectRequest` | `{newDate}` / `{createdSignal, updatedDecision}` |

**`AdvisorTurnResponse`** (FE-facing): `{ reply, recommendCounsellor:boolean, recommendationStrength:"NONE"|"SOFT"|"STRONG" }`. (Full `AdvisorTurnResult` incl. signals is internal — persisted to `StudentInsight`, not returned to the student.)

**`ManagerOpportunityResponse`**: `{ highestIntent[], highestRevenueOpportunity[], financialConcernDistribution[], counsellorLoad[], dropoffReasons[], expectedConversion }`.

---

## 9. DTO Structure

- **Requests:** `LoginRequest{email}` · `AdvisorMessageRequest{text}` · `ExploreActionRequest{ActionType type, JsonNode payload}` · `BookingRequest{Instant slot, String type}` · `OutcomeRequest{OutcomeType, String note}` · `InjectRequest{studentId, SignalType}`.
- **Responses:** `ExploreResponse`, `AdvisorTurnResponse`, `BriefResponse`, `DecisionSummary`, `StudentDetailResponse{profile, currentStage, journey[], timeline[](incl chat), signalsSummary, decision, meetingPrep, previousOutcomes[]}`, `DecisionResponse`, `MeetingPrepResponse`, `ManagerOpportunityResponse`, `TimelineItem{type,label,at}`.
- **Engine (internal):** `DecisionContext` (typed + conversation + exploration signals + previousOutcomes; JSON-serialisable → Claude payload + `LlmInteraction.request`), `DeterministicDecision`, `SignalContribution{signal, points}`.
- **LLM records (structured output):**

```java
// Student advisor — ONE call returns reply + control + extracted signals (live "conversation → signals")
public record AdvisorTurnResult(
  @JsonPropertyDescription("Helpful, study-abroad-only reply. Politely refuse out-of-domain questions.")
  String reply,
  @JsonPropertyDescription("HIGH if answerable from available info; LOW if profile-specific / needs a human")
  AnswerConfidence answerConfidence,
  @JsonPropertyDescription("true only when a counsellor would genuinely help (LOW confidence or profile-specific)")
  boolean recommendCounsellor,
  @JsonPropertyDescription("NONE | SOFT (medium confidence) | STRONG (low/guarantee/which-should-I-choose)")
  RecommendationStrength recommendationStrength,
  ConversationSignals signals
) {}

public record ConversationSignals(
  boolean scholarshipInterest,
  ConcernLevel financialConcern, ConcernLevel roiConcern, ConcernLevel visaConcern,
  ConcernLevel placementConcern, ConcernLevel countryConcern, ConcernLevel courseFitConcern,
  String countryPreference, String coursePreference,
  @JsonPropertyDescription("0-100") int trustLevel,
  @JsonPropertyDescription("0-100") int confidenceLevel,
  @JsonPropertyDescription("0-100") int engagementLevel,
  @JsonPropertyDescription("2-3 sentence rolling summary of the student's situation & goals")
  String conversationSummary
) {}

public record DecisionReasoning(            // unchanged from v1
  BlockerType primaryBlocker, String blockerEvidence, Owner recommendedOwner, Channel recommendedChannel,
  List<String> talkingPoints, String nextBestAction, String whatsappDraft, String expectedMilestone,
  String reasoning, int confidence) {}

public record MeetingPrep(                  // new — the counsellor briefing
  String conversationSummary, List<String> studentGoals, List<String> mainConcerns,
  String behaviourSummary, List<String> questionsAlreadyAsked, String recommendedOpening,
  List<String> thingsNotToRepeat, List<String> talkingPoints, String nextBestAction) {}
```

---

## 10. Service-Layer Architecture

| Service | Responsibility |
|---|---|
| **AuthService** | Resolve seeded user by email → issue role-scoped JWT (STUDENT/COUNSELLOR/MANAGER). |
| **StudentExploreService** ◆ | Serve filtered universities; record VIEW/LIKE/SHORTLIST/REMOVE/COMPARE/FILTER → write typed signal rows (LikedCourse/ShortlistCollege incl. REMOVED) **and** update `StudentInsight` exploration fields. |
| **AdvisorService** ◆ | `turn(convId, text)`: assemble history + `StudentInsight` + relevant universities → `ClaudeGateway.advisorTurn` → persist USER+ASSISTANT `ChatMessage`, **upsert `StudentInsight` conversation signals**, return FE-safe reply + recommendation. |
| **BookingService** ◆ | Create `AppointmentEvent`+`Milestone` → `DecisionService.recompute` + `MeetingPrepService.prepare` (the hand-off). |
| **DecisionService** ★ | Build `DecisionContext` (typed + conversation + exploration + outcomes) → `DecisionEngine.evaluate` (pure) → `ClaudeGateway.reason` → persist `Decision`. |
| **MeetingPrepService** ◆ | `prepare(studentId)`: assemble conversation + signals + decision → `ClaudeGateway.prepareMeeting` → persist `MeetingPrep`. Pre-warmed; recomputed on booking. |
| **BriefService** | "Interacted yesterday" count + ranked flagged queue from `Decision` snapshots. |
| **StudentService** | Profile, stage, journey, **timeline = computed union** of typed signals + chat turns + booking. |
| **OutcomeService / LearningLoopService** | Record outcome → rule-based `SignalWeight` nudge → `recompute`. |
| **ManagerService** ◆ | **Opportunity-first** aggregates (highest intent, revenue opportunity, financial-concern distribution, load, drop-off reasons, expected conversion). |
| **SimulationService** | `advanceDay()` · `inject()`. |

**Transactionality:** writes `@Transactional`; engine pure; **Claude calls outside any held DB lock** (read context → close tx → call Claude → open write tx to persist).

---

## 11. Repository Layer (Spring Data JPA)

```java
interface StudentRepository extends JpaRepository<Student,String> {
  @EntityGraph(attributePaths={"insight","shortlist","likedCourses","shortlistFeedback","appointments",
      "milestones","payments","financing","documents","conversations","outcomes"})
  Optional<Student> findWithSignalsById(String id);
  List<Student> findByCounsellorId(String counsellorId);
}
interface ChatConversationRepository extends JpaRepository<ChatConversation,String> {
  Optional<ChatConversation> findByStudentId(String studentId);   // one per student
}
interface ChatMessageRepository extends JpaRepository<ChatMessage,String> {
  List<ChatMessage> findByConversationIdOrderBySeqAsc(String conversationId);
}
interface StudentInsightRepository extends JpaRepository<StudentInsight,String> {
  Optional<StudentInsight> findByStudentId(String studentId);
}
interface DecisionRepository extends JpaRepository<Decision,String> {
  Optional<Decision> findByStudentIdAndForDate(String studentId, LocalDate forDate);
  List<Decision> findByForDateAndStudentCounsellorId(LocalDate forDate, String counsellorId);
}
interface OutcomeRepository extends JpaRepository<Outcome,String> {
  List<Outcome> findByStudentIdOrderByAtDesc(String studentId);
}
interface SignalWeightRepository extends JpaRepository<SignalWeight,String> { Optional<SignalWeight> findBySignal(String s); }
interface LlmInteractionRepository extends JpaRepository<LlmInteraction,String> {}
```

---

## 12. AI Decision Engine Architecture (deterministic, pure Java — **structure unchanged**, inputs expanded)

`com.leap.sdi.engine` — no Spring, no I/O, fully unit-tested. Same shape as v1 (flyer's `CriticalityScoreCalculator` + `PriorityActionFacadeCsp`). **v2 only adds new input signals to the existing weighted sum + blocker rules — no new components.**

```
DecisionEngine.evaluate(DecisionContext) → DeterministicDecision
   ├─ ReadinessScorer     readiness = clamp(0,100, Σ weight[s]·recencyDecay(age)·norm(value))
   │                       inputs (v1 typed) stage·payment·shortlistFeedback·booking·attendance·
   │                       shortlist·like·docs·financing  +  (v2 NEW) CHAT_ENGAGEMENT(engagementLevel),
   │                       EXPLORATION_DEPTH(views+compares+filters), STATED_INTENT(asked-about-applying),
   │                       TRUST(trustLevel)  → {readiness, band, contributions[]}
   ├─ BlockerInferencer   rules over concern signals — now fused from BOTH typed funnel state AND
   │                       conversation signals (financial/visa/placement/country/courseFit concerns
   │                       lifted from StudentInsight) → candidate BlockerType + evidence
   ├─ NbaCandidateGenerator (stage,band,blocker) → candidate actions
   ├─ OwnerChannelRouter   financial→FINANCE_COUNSELLOR+CALL · disengagement+low→AI_CALL · high→COUNSELLOR+CALL …
   └─ ConfidenceCalculator f(signal density, recency, blocker clarity, conversation depth)
```

- Weights live in `SignalWeight` (DB, defaulted from the research ranking + new conversation weights), passed *into* the pure engine (I/O-free; learning loop tunes them).
- Bands: HOT ≥80 · WARM 60–79 · COOL 40–59 · AT_RISK <40.
- **Contributions** rendered in the UI (incl. new conversation lines, e.g. "AI chat engagement +9 · Financial concern (from chat) −7"). Explainability non-negotiable.
- Closed blocker set (FINANCIAL/FAMILY/COURSE_FIT/DOCUMENTS/DISENGAGEMENT/COUNTRY/NONE) — no admit-chance, no comparison.
- Engine proposes; **Claude `reason` finalises** narrative/NBA/owner/channel within the enums; **the 0–100 score is always the engine's.**

---

## 13. Claude Gateway Architecture (one choke point, **three tasks**)

`com.leap.sdi.llm` — synapse-style. Official `com.anthropic:anthropic-java` SDK. Live `claude-opus-4-8` only. Every call logged → `LlmInteraction` (synapse `log-interaction-details` parity). Each task has its own **frozen, prompt-cached** system prompt in `resources/prompts/`.

```java
public interface ClaudeGateway {
  AdvisorTurnResult advisorTurn(List<ChatMessage> history, StudentInsight insight, List<University> ctx, String userText);
  DecisionReasoning reason(DecisionContext ctx, DeterministicDecision det);
  MeetingPrep       prepareMeeting(MeetingContext ctx);
}
```

Representative call (exact builder methods verified against the SDK at implementation time — write-then-compile-fix per the Anthropic Java SDK guidance):
```java
StructuredMessageCreateParams<AdvisorTurnResult> p = MessageCreateParams.builder()
  .model(Model.CLAUDE_OPUS_4_8)
  .maxTokens(2000)
  .thinking(ThinkingConfigAdaptive.builder().build())                 // adaptive; NO budget_tokens
  .outputConfig(OutputConfig.builder()
      .effort(OutputConfig.Effort.MEDIUM)                             // reproducible + fast
      .format(JsonOutputFormat.from(AdvisorTurnResult.class)).build())// structured (record→schema)
  .systemOfTextBlockParams(List.of(TextBlockParam.builder()
      .text(advisorSystemPrompt)                                      // frozen, domain-gated, confidence rules
      .cacheControl(CacheControlEphemeral.builder().build()).build()))// cached → all turns share prefix
  .messages(historyAsMessages)                                        // the persistent conversation
  .addUserMessage(promptBuilder.advisorUserPayload(insight, ctx, userText))
  .build();
```

Per-task design:
| Task | Shape | System-prompt encodes |
|---|---|---|
| **advisorTurn** | multi-turn chat → `AdvisorTurnResult` (structured) | study-abroad **domain gate** (polite refusal for off-domain e.g. "2+2", "PM of India"); **confidence→counsellor** rule (HIGH continue · MEDIUM soft · LOW/profile-specific/"guarantee"/"which should I pick" → STRONG); natural, never-forced recommendation; **extract conversation signals** every turn |
| **reason** | single structured → `DecisionReasoning` | role, closed blocker set, honesty guardrails (no admit-chance/comparison; evidence from provided signals only) |
| **prepareMeeting** | single structured → `MeetingPrep` | "prepare a counsellor to understand this student in 2 minutes"; summary/goals/concerns/behaviour/questions-asked/opening/things-not-to-repeat/talking-points/NBA — grounded in the conversation + signals |

Key decisions (unchanged): **no `temperature`** (removed on opus-4-8 → 400); determinism via record-constrained structured output + frozen cached prompt + `effort: medium`; prompt caching per task; **resilience = persisted real outputs** (a blip re-reads the snapshot; "Regenerate" is the live call); SDK retries (2) + 30s timeout. **Live only — never mocked.**

---

## 14. Learning Loop Architecture *(unchanged; now also fed by conversation signals)*

```
Outcome ──▶ LearningLoopService
            ├─ append to previousOutcomes (→ next DecisionContext + next MeetingPrep)
            ├─ nudge SignalWeight (bounded): BLOCKER_CONFIRMED→×1.05(cap) · BLOCKER_WRONG→×0.95(floor)
            └─ DecisionService.recompute(studentId, today)   // fresh live Claude reasoning
advance-day ──▶ DemoClock.today++ ──▶ regenerate decisions ──▶ brief reflects yesterday
```
Conversation signals (engagement/trust/concerns) are first-class inputs, so as the student chats the next decision/meeting-prep get richer — honest, rule-based weight tuning, no trained model. Future (named): ingest Gangajal `conversation_risk_log`; train a propensity model on accumulated outcomes.

---

## 15. Authentication Flow

Minimal but real, now **three roles**:
```
/login (email only, seeded — no password)
  → AuthService.resolve(email) → JwtService.issue(userId, role∈{STUDENT,COUNSELLOR,MANAGER})
Frontend AuthContext stores token; fetch client adds Bearer; JwtAuthFilter sets Authentication.
SecurityConfig:
  public:    /auth/login, /sim/**
  STUDENT:   /explore/**, /advisor/**, /booking
  COUNSELLOR:/brief, /students/**
  MANAGER:   /manager/**
```
No passwords/refresh/user-CRUD (Phase 3). Demo presenter logs in as student, then switches role (a dev **role-switcher** avoids re-login mid-demo). Fallback if time collapses: `X-User-Id` header + interceptor.

---

## 16. Complete Frontend Page Hierarchy

```
app/layout.tsx (Providers: QueryClient + AuthContext + Toaster + DemoBar)
├─ login                  — role-aware login → role redirect
├─ explore  ◆ (STUDENT hero) — FilterBar · UniversityCard grid (view/like/shortlist/compare/remove) ·
│                              CompareTray · AdvisorPanel (persistent chat, ChatBubble, BookCounsellorCTA)
├─ booking  ◆            — slot pick → hand-off confirmation
├─ brief                 — Daily Action Brief (COUNSELLOR) : BriefHeader · QueueCard[] · ReadinessGauge
├─ students/[id]         — DecisionCard · ContributionBreakdown · **MeetingPrepCard ◆** · TalkingPoints ·
│                          Timeline (incl. chat turns) · OutcomeForm · PreviousOutcomes · RegenerateButton
├─ workspace  (stretch)  — work-through queue
└─ manager  ◆            — OpportunityList · RevenueOpportunity · ConcernDistribution · CounsellorLoad ·
                           DropoffReasons · ExpectedConversion
```

---

## 17. Navigation Flow (student-first)

```
/login ─(STUDENT)─▶ /explore  ──chat with Advisor──▶ (STRONG rec) ──▶ /booking ──▶ hand-off
        (COUNSELLOR)▶ /brief ──click──▶ /students/[id] (Decision + AI Meeting Prep) ──outcome──▶ next
        (MANAGER)──▶ /manager (opportunities)
Demo role-switcher (top bar) flips STUDENT⇄COUNSELLOR⇄MANAGER without re-login.
Demo controls: advance-day · inject (optional).
```

---

## 18. State Management Approach

- **Server state:** TanStack Query — `useExplore`, `useConversation`, `useBrief`, `useStudent`, `useMeetingPrep`, `useManagerOpportunities`. Mutations (`useSendMessage`, `useExploreAction`, `useBook`, `useRecordOutcome`) invalidate the right queries so UI updates for free.
- **Advisor chat:** `useSendMessage` appends optimistic USER bubble, shows a typing indicator, then renders the returned reply + conditionally the Book CTA (`recommendationStrength != NONE`). No token streaming in v2 (stretch).
- **Auth/session:** small React `AuthContext` (`{token, role, userId, name}`) + localStorage; role-switcher updates it.
- **Local UI:** `useState` (filters, compare tray, chat input). **No Redux/Zustand.**

---

## 19. Database Schema (provisioning) *(unchanged from v1, 21 tables)*

`ddl-auto=create-drop` (Hibernate generates schema; **no Flyway/Liquibase** for the demo — production parity noted). `application.yml`: Postgres datasource, JSON via `@JdbcTypeCode(SqlTypes.JSON)`, `open-in-view=false`. `docker-compose` Postgres 16. `.env`: `ANTHROPIC_API_KEY`, `DATABASE_URL`, `JWT_SECRET`.

---

## 20. Seed Data Design

`DataSeeder implements CommandLineRunner` (empty DB), deterministic (fixed RNG seed + `DemoClock.today=2026-06-26`):
1. **Catalog:** ~20 universities / ~40 courses (US/UK/Canada/Australia).
2. **People:** 1 Manager · 3 Counsellors (incl. 1 `FINANCE_COUNSELLOR`) · **plus seeded Student logins**.
3. **15 archetype students:** `JourneyGenerator` → realistic journey to the drop-off stage; `EventEmitter` writes typed signals; `ConversationScript` ◆ writes a short **authored transcript** into `ChatConversation`/`ChatMessage` and seeds `StudentInsight` exploration fields. (Transcript *content* is demo data — exactly like the journey data.)
4. **Signal weights:** defaults from the research ranking + conversation weights.
5. **REAL Claude pre-warm (per student, parallelised, bounded executor):**
   - `advisorTurn`-style **extraction** over the seeded transcript → real `ConversationSignals` into `StudentInsight` (so even seeded signals are real Claude output, persisted),
   - `reason` → `Decision`, `prepareMeeting` → `MeetingPrep`.
   ≈ 3 calls × 15 ≈ 45 one-time calls; document the ~30–60s boot. **Lite-seed flag** (5 students) for fast iteration.
6. **The live demo student** is driven on stage in real time — every advisor turn, extraction, decision, and meeting-prep is a fresh live Claude call. **No reasoning is ever mocked.**

---

# PHASE 2 — FEATURE BREAKDOWN (implementation checklist)

Ordered by dependency; reordered so the **student hero** lands early. BE/FE noted. Times assume AI-assisted codegen, solo.

| # | Task | Goal | Files (create) | Depends | Output | Est |
|---|---|---|---|---|---|---|
| T0 | Repo + infra | one-command bring-up | `docker-compose.yml`, `README.md`, `.env.example` | — | Postgres reachable | 20m |
| T1 | BE scaffold | app boots | `pom.xml`, `SdiApplication`, `application.yml`, `JacksonConfig`, `DemoClock`, `AsyncConfig` | T0 | 8080 up, connects PG | 40m |
| T2 | Enums + common | shared types | `common/enums/*` (incl. AnswerConfidence/RecommendationStrength/ConcernLevel), `ApiException`, `GlobalExceptionHandler`, `Ids` | T1 | clean error JSON | 30m |
| T3 | Entities (21) | JPA model incl. Chat*/StudentInsight | `entity/*` | T2 | ddl creates 21 tables | 1.25h |
| T4 | Repositories | data access | `repository/*` + `findWithSignalsById` | T3 | save/find pass | 30m |
| T5 | Engine: scoring | deterministic readiness (+conversation/exploration inputs) | `engine/ReadinessScorer`, `dto/engine/*` | T2 | JUnit: context→score+contributions | 1h |
| T6 | Engine: blocker/nba/routing/confidence | candidates + routing (concerns fused from chat+funnel) | `engine/*`, `DecisionEngine` | T5 | JUnit per archetype | 1.5h |
| T7 | Claude gateway (3 tasks) | live reasoning | `llm/ClaudeGateway`,`AnthropicClaudeGateway`,`PromptBuilder`,`AnthropicConfig`, `dto/llm/{AdvisorTurnResult,ConversationSignals,DecisionReasoning,MeetingPrep}`, `resources/prompts/{advisor,decision,meeting-prep}.txt` | T6 | one real call per task → validated records; logged | 2h |
| T8 | DecisionService | orchestrate + persist | `service/DecisionService` | T4,T6,T7 | snapshot persisted | 45m |
| T9 | MeetingPrepService | counsellor briefing | `service/MeetingPrepService` | T7,T8 | MeetingPrep persisted | 30m |
| T10 | Auth (3 roles) | JWT login + role gates | `security/*`,`config/SecurityConfig`,`service/AuthService`,`controller/AuthController`,`dto/request/LoginRequest` | T1 | role-gated 401s | 45m |
| T11 | Student Explore API | universities + actions → signals | `service/StudentExploreService`,`controller/StudentExploreController`,`dto/{ExploreResponse,ExploreActionRequest}` | T3,T4,T10 | filter + actions update StudentInsight/typed rows | 1h |
| T12 | Advisor API ◆ | persistent chat + live signals | `service/AdvisorService`,`controller/AdvisorController`,`dto/{AdvisorMessageRequest,AdvisorTurnResponse}` | T7,T11 | message → reply + signals persisted + CTA flag | 1.25h |
| T13 | Booking + hand-off ◆ | book → recompute + prep | `service/BookingService`,`controller/BookingController`,`dto/BookingRequest` | T8,T9,T12 | booking returns {appointment, decision, meetingPrep} | 45m |
| T14 | Seeder + simulator | the world + real pre-warm | `seed/*` (incl. `ConversationScript`) | T8,T9 | boot → 15 students, transcripts, real decisions/prep | 2h |
| T15 | Brief API | morning queue | `service/BriefService`,`controller/BriefController`,`dto/Brief*` | T8,T14 | counts + ranked queue | 40m |
| T16 | Student + Decision + MeetingPrep API | detail | `service/StudentService`,`controller/{Student,Decision}Controller`,`dto/{StudentDetailResponse,MeetingPrepResponse,TimelineItem}` | T8,T9 | full detail incl. meetingPrep + chat timeline | 45m |
| T17 | Outcome + learning loop | record + re-score | `service/{OutcomeService,LearningLoopService}`,`controller/OutcomeController`,`dto/OutcomeRequest` | T8 | outcome→nudge→updated decision | 45m |
| T18 | Manager opportunity API ◆ | opportunity aggregates | `service/ManagerService`,`controller/ManagerController`,`dto/ManagerOpportunityResponse` | T8,T14 | 6 opportunity panels' data | 45m |
| T19 | Simulation API | advance-day + inject | `service/SimulationService`,`controller/SimulationController`,`dto/InjectRequest` | T8 | works | 30m |
| T20 | FE scaffold | Next + shadcn + providers + role-switcher | `frontend/*`, `lib/{apiClient,auth,types,queries}` | T0 | shell + login redirect | 45m |
| T21 | FE login + shell | auth + role nav | `app/login`, top nav, guards, DemoBar | T10,T20 | role redirect; Bearer | 30m |
| T22 | **FE Student Explore + Advisor ◆ (hero)** | the entry experience | `app/explore`, `student/{FilterBar,UniversityCard,CompareTray,AdvisorPanel,ChatBubble,BookCounsellorCTA}` | T11,T12,T21 | browse + chat + signals + CTA | 2h |
| T23 | FE Booking ◆ | hand-off | `app/booking` (or modal) | T13,T22 | book → confirmation | 30m |
| T24 | FE Student Detail + Meeting Prep ◆ | counsellor view | `app/students/[id]`, `counsellor/{DecisionCard,ReadinessGauge,ContributionBreakdown,MeetingPrepCard,TalkingPoints,Timeline,OutcomeForm}` | T15,T16,T17 | decision + AI meeting prep + outcome | 1.5h |
| T25 | FE Manager opportunity ◆ | opportunity-first | `app/manager`, `manager/*` (Recharts) | T18,T21 | 6 panels | 1h |
| T26 | FE Brief | morning queue | `app/brief`, `counsellor/QueueCard` | T15,T21 | queue renders | 45m |
| T27 | Demo controls + polish + script | stage-ready | `docs/demo-script.md`, loading/empty states, role-switch smoothness | all | full student→counsellor→manager run | 1.5h |

**Demo-critical (hero) path:** T0→T1→T2→T3→T4→T5→T6→T7→T8→T9→T10→T11→T12→T13→T14→T20→T21→T22→T23→T24→T26 (+T18/T25 for the manager close). **Stretch:** workspace work-through, SSE chat streaming, inject control, full 6-panel manager.

---

# PHASE 3 — FINAL REVIEW (Staff-Engineer design review of v2)

> Conclusions are reflected in Phase 1/2 above. This is the reasoning trail, focused on what the **student-side addition** changes.

### The honest scope reality
v2 is a **bigger build than v1** (added: a student app with a real chat advisor, a 2nd and 3rd Claude task, 3 new entities, exploration + conversation signal capture, opportunity manager). Realistic full build ≈ **15–17h** — more than a single uninterrupted person-day if *everything* is polished. **Therefore the hero path is non-negotiable and explicitly scoped:** Student Explore + Advisor + live signals (T22), the hand-off (T13/T23), Counsellor Decision + AI Meeting Prep (T24), and a lightweight Manager opportunity close (T25/T18). Everything else is stretch. This still tells the *entire* "one interaction powers the system" story end-to-end.

### Decisions challenged → verdict
1. **One combined advisor call (reply + signals) vs. two calls (chat, then extract).** *Verdict: COMBINE (one structured call/turn).* Halves latency/cost, gives **live** signal updates, and is simpler to demo. Separation into two calls is the production evolution (note it). Trade-off accepted: one prompt does two jobs — mitigated by a tight schema.
2. **Chat streaming.** *Verdict: STRETCH.* Structured output → no token streaming; a typing indicator + ~2–4s reply is fine and far more reliable on stage than wiring SSE. Streaming chat only if T22 lands early.
3. **`StudentInsight` as one singleton row (exploration + conversation signals) vs. many tables.** *Verdict: ONE ROW.* Keeps entity count sane (+1 not +5), is exactly "current state," and the engine reads it in one fetch. History lives implicitly in `ChatMessage` + per-turn control fields.
4. **Keep `ConversationSummary` (Gangajal seam) now that we have real `ChatConversation`?** *Verdict: KEEP (cheap).* It's the post-booking call/WhatsApp risk seam — distinct from the pre-booking student-AI chat — and it carries the "consume Gangajal, don't rebuild it" roadmap story. Re-evaluate if time is tight (it's a clean cut).
5. **Compare UI.** *Verdict: KEEP MINIMAL.* A CompareTray (pick 2–3 → simple attribute table) is enough; "compared" is tracked as an exploration signal. No elaborate comparison engine (and the honesty guardrail says no admit-chance comparison anyway).
6. **Domain gate placement.** *Verdict: prompt-level.* The advisor system prompt refuses off-domain politely; no separate classifier call (keeps it 1 call/turn). A cheap keyword pre-filter is an optional optimisation, not needed.
7. **Counsellor-recommendation logic in the model vs. in code.** *Verdict: model decides `recommendationStrength`, FE renders the CTA deterministically.* The "never forced, confidence-aware" nuance is exactly what an LLM is good at; the FE just maps `NONE/SOFT/STRONG` → no-CTA / inline-suggestion / prominent-CTA.
8. **Seed cost (~45 real Claude calls).** *Verdict: ACCEPT + lite-seed flag.* One-time, parallelised; ~30–60s boot. A 5-student lite seed keeps dev-loop fast. Honours "live only" (even seeded signals are real Claude output).
9. **MeetingPrep vs. extending DecisionReasoning.** *Verdict: SEPARATE record/task.* It's a distinct counsellor artifact with its own fields and its own UI surface; muddling it into the decision reasoning would bloat both. Two pre-warmed structured calls per student is cheap.
10. **Engine "no changes" requirement.** *Verdict: HONOURED.* No new engine components — conversation/exploration signals are just new entries in the existing weighted input set + blocker rules. The 0–100 score remains deterministic.

### Removed / deferred to fit a day
- SSE chat streaming · workspace work-through · inject control (→ optional) · elaborate compare · email/refresh-token auth · Liquibase · Redux/Zustand · (contingency) `ConversationSummary`.

### Kept because it makes the demo *stronger*
- **The hand-off** (student books → counsellor instantly has AI Meeting Prep + Decision) — the single most powerful 15 seconds: "the system did the counsellor's homework before the call."
- **Live conversation → signals** (one structured call/turn) — proves "AI learns continuously."
- **Deterministic score + visible contributions** (now incl. chat-derived lines) — beats a black-box chatbot.
- **One gateway, three tasks, all logged** — the synapse parity story ("we already centralise + observe our LLM fleet").
- **Opportunity-first manager** — speaks the founders' language (revenue, intent, conversion), not vanity analytics.

### Residual risks (accepted, mitigated)
- **Scope** → strict hero path; stretch clearly fenced.
- **Advisor reply quality while also extracting** → tight schema + a focused system prompt; `effort: medium`.
- **Boot time / key dependency** → parallel pre-warm + lite-seed; persisted snapshots make the demo blip-proof.
- **Live advisor latency on stage** → typing indicator; pre-warmed seeded students mean only the *demo* student calls live.

### Final verdict
**A complete, closed-loop product that is still demoable in a day via the fenced hero path.** The student-side addition is not scope creep — it's the missing loop the research identified (conversations → next-best-action), and it makes the pitch land harder. Approved for implementation pending sign-off.

---

# DEMO FLOW (v2 — authoritative; supersedes blueprint §20)

The audience watches one student interaction light up the whole system.

1. **(0:00) Student logs in** → lands on **Explore**. Sets country/budget/course/intake.
2. **(0:30) Student explores** — views, likes, shortlists, compares, removes a few universities. (Behaviour signals accruing silently.)
3. **(1:00) Student talks to the AI Advisor** (one persistent panel): "Which of these is better for ROI?", "Do I get scholarships?", "What about placements?" — Advisor answers in-domain, refuses "What's 2+2?" politely. As the student probes a profile-specific question ("Will I *definitely* get in / which should I finally pick?"), the Advisor **naturally suggests a counsellor** (STRONG).
4. **(2:00) AI has learned continuously** — show (dev peek) that the conversation produced signals: *financial concern: MED, ROI concern: HIGH, scholarship interest, engagement 84*.
5. **(2:15) Student books a counsellor** → the hand-off fires (recompute + meeting prep).
6. **(2:30) Switch to Counsellor** (role-switcher) → open that student → **AI Meeting Preparation** is already there: summary, goals, main concerns, questions already asked, recommended opening, things-not-to-repeat, talking points — plus **Decision Intelligence** (readiness with contributions, primary blocker = FINANCIAL, owner = finance counsellor, channel = call, NBA). *"The system did the counsellor's homework before the call."*
7. **(3:15) Counsellor records an outcome** → learning loop nudges → (advance-day) tomorrow's brief reflects it.
8. **(3:30) Switch to Manager** → **opportunity view**: highest-intent students, highest revenue opportunity, financial-concern distribution, counsellor load, drop-off reasons, expected conversion. *"One student interaction → intelligence across the whole org."*
9. **(3:50) The ask:** "Leap already does score-driven NBA for agents (GeeBee) and conversation intelligence after the fact (Gangajal). This makes it **prospective**, on the student funnel, and it turns every AI conversation into the next best action. *Why are we not already doing this?*"

---

## Approval Gate (LLD v2)

Confirm and I begin **module by module** (Phase 2 order, T0→T1):
1. **Combined advisor call** (one structured Claude call/turn → reply + signals + recommendation) — approved, or do you want chat and signal-extraction as two separate calls?
2. **21-entity model** (+`ChatConversation`, `ChatMessage`, `StudentInsight`) — approved?
3. **Hero-path scoping** (student explore+advisor+hand-off + counsellor decision+meeting-prep + light manager are must-have; workspace/streaming/inject are stretch) — agreed?
4. **`recommendationStrength` (NONE/SOFT/STRONG)** drives the Book-Counsellor CTA — good, or a different rule?
5. Anything in Phase 3 to re-decide before I build?

On "approved," I start at **T0 (repo + docker-compose + README)** and proceed module by module, pausing for review at the milestones you choose.
