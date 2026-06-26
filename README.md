# Scholar Decision Intelligence

> **One student conversation becomes intelligence across the org.**
> A student chats with an AI advisor → the platform turns that conversation into behavioural signals → a **deterministic Decision Engine + LLM reasoning** produces an **AI Brief and a readiness score** for the counsellor → opportunity insight for the manager → and every recorded outcome makes the next recommendation sharper.

**The one-line story:** *Today, counsellors spend the first 20 minutes of every call working out who the student even is. Scholar Decision Intelligence gives those 20 minutes back — so they spend them actually helping.*

<p>
  <img alt="Next.js 14" src="https://img.shields.io/badge/Next.js-14-000000?logo=next.js&logoColor=white">
  <img alt="Spring Boot 3" src="https://img.shields.io/badge/Spring%20Boot-3-6DB33F?logo=springboot&logoColor=white">
  <img alt="Java 17" src="https://img.shields.io/badge/Java-17-007396?logo=openjdk&logoColor=white">
  <img alt="PostgreSQL 16" src="https://img.shields.io/badge/PostgreSQL-16-4169E1?logo=postgresql&logoColor=white">
  <img alt="LLM" src="https://img.shields.io/badge/LLM-Claude%20%2F%20OpenAI--compatible-4F46E5">
</p>

> Standalone AI-hackathon product. Not a production Leap service and not wired to any production data — it reuses Leap-style architecture and funnel logic as a reference only.

---

## Deck & screens

- **▶ Product walkthrough deck:** [`docs/presentation.html`](docs/presentation.html) — a self-contained 13-slide product review (open in any browser; arrow keys to navigate, press **N** for speaker notes).
- **Slide content (for editing in PPT/Slides):** [`docs/PRESENTATION.md`](docs/PRESENTATION.md)

| Counsellor daily brief | AI Brief | Handoff |
|---|---|---|
| ![Daily brief](docs/screenshots/01-daily-brief-neha.png) | ![AI Brief](docs/screenshots/02-ai-brief-aarav.png) | ![Handoff](docs/screenshots/07-handoff-confirmation.png) |

---

## The problem

Study-abroad counsellors juggle 40–60 active students. They have no memory between touchpoints, so every call restarts from a name and a phone number:

- The **student** doesn't know what's actually right for their goals and budget.
- The **counsellor** doesn't know enough to personalise — prep is manual and slow.
- **Expectations** (dream universities) rarely match budget and profile.
- Everyone gets roughly the **same advice**.

Root cause: *there is no shared understanding of the student across the journey.*

## What it does

A single AI loop spanning three personas:

```
Student explores + chats with the AI Advisor
        │  (free text — no forms)
        ▼
Conversation → behavioural signals + structured profile
        ▼
Deterministic Decision Engine  ──►  0–100 readiness + band (HOT/WARM/COOL/AT-RISK)
        │                            owner, channel, primary blocker, confidence
        ▼
LLM reasoning  ──►  AI Brief (snapshot, goals, concerns, opening line,
        │             "don't repeat", talking points, WhatsApp draft, alternatives)
        ▼
Student books → counsellor opens a prepared brief, not a blank page
        ▼
Counsellor records the outcome  ──►  engine re-weights signals  ──►  sharper next brief
```

### Key features

**Student**
- Explore 40 universities with live filters; shortlist & compare
- **Leap Advisor** — a real LLM conversation that answers questions *and* silently builds the profile
- Booking that triggers an **instant AI handoff** to the counsellor

**Counsellor**
- **Daily ranked action queue** — who to call first, and why
- **AI Brief** — understand any student in two minutes
- **Profile + Profile-Fit gauge** — expectations vs. realistic options
- **Alternative universities, with reasons** — the counsellor's hardest job, in seconds
- **Talking points + a ready-to-send WhatsApp draft**
- **Outcome capture** that feeds the learning loop

**Manager**
- Funnel intelligence, counsellor load, concern distribution, drop-off reasons
- Product opportunities (IELTS prep, loans, scholarships) surfaced automatically

## The Decision Engine (the differentiator)

The number is **always the engine's** — the LLM only reasons about it, never invents it. Readiness is a transparent, auditable weighted sum:

```
readiness = clamp(0, 100, baseline + Σ weight[signal] × normalize(value))
```

- **Funnel signals** (positive): counselling stage (dominant), fee paid, session booked, attended, shortlisted, liked, documents, financing.
- **Conversation signals** (from chat): engagement, trust, exploration depth, stated intent.
- **Negative drags**: colleges removed, and financial / country / course-fit concerns (HIGH −8, MEDIUM −4).
- **Bands**: HOT ≥ 80 · WARM 60–79 · COOL 40–59 · AT-RISK < 40.
- Every term becomes a **visible contribution line**, so a counsellor can see *why* the score is what it is. The learning loop only re-weights signals — the maths stays deterministic.

See [`docs/LOW_LEVEL_DESIGN.md`](docs/LOW_LEVEL_DESIGN.md) for the full spec.

## Architecture

```mermaid
flowchart LR
  subgraph FE["Frontend · Next.js 14"]
    EX[Explore + Advisor chat]
    BK[Booking]
    CW[Counsellor workspace]
  end
  subgraph BE["Backend · Spring Boot 3"]
    ADV[Advisor service]
    ENG[Decision Engine]
    BRF[AI Brief service]
    LRN[Learning loop]
  end
  AI[(AI Gateway - OpenAI-compatible)]
  DB[(PostgreSQL 16)]

  EX --> ADV --> AI
  ADV --> DB
  BK --> BRF
  DB --> ENG --> BRF --> AI
  BRF --> CW
  CW -->|record outcome| LRN --> DB
```

- **Frontend:** Next.js 14 (App Router), React, TanStack Query, Tailwind, Framer Motion, Radix UI.
- **Backend:** Java 17, Spring Boot 3, Spring Data JPA / Hibernate, PostgreSQL 16.
- **AI:** provider-agnostic, OpenAI-compatible gateway (Claude / Qwen / any model). The engine is deterministic; the model authors prose and reasoning only.

## Run locally

```bash
cp .env.example .env            # set AI_API_KEY / AI_BASE_URL / AI_MODEL
docker compose up -d            # PostgreSQL 16 on :5432
cd backend  && ./mvnw spring-boot:run     # API on :8080  (seeds the demo world on first boot)
cd frontend && npm install && npm run dev # UI on :3000
```

Demo controls (advance-day / inject signals) are hidden unless `NEXT_PUBLIC_DEMO_TOOLS=true`.

**Demo logins** (any new email also starts a fresh student journey):

| Role | Email |
|---|---|
| Student | `aarav.student@sdi.demo` |
| Counsellor | `neha.counsellor@sdi.demo` |
| Finance counsellor | `sameer.finance@sdi.demo` |

## Project structure

```
scholar-decision-intelligence/
├── frontend/                 # Next.js 14 app (student + counsellor + manager)
├── backend/                  # Spring Boot API, Decision Engine, AI gateway, seeders
├── docs/
│   ├── presentation.html     # self-contained product-review deck
│   ├── PRESENTATION.md        # slide content (end to end)
│   ├── LOW_LEVEL_DESIGN.md    # engineering source of truth
│   ├── screenshots/           # curated product screenshots
│   └── README.md              # docs index
├── TECHNICAL_BLUEPRINT.md     # product & strategy
├── CHANGELOG.md
└── docker-compose.yml
```

## Documentation

| Document | What it covers |
|---|---|
| [`TECHNICAL_BLUEPRINT.md`](TECHNICAL_BLUEPRINT.md) | Product vision & strategy |
| [`docs/LOW_LEVEL_DESIGN.md`](docs/LOW_LEVEL_DESIGN.md) | Engineering source of truth (engine, schema, APIs) |
| [`docs/presentation.html`](docs/presentation.html) | Product-review deck (open in a browser) |
| [`docs/PRESENTATION.md`](docs/PRESENTATION.md) | Full slide content, end to end |
| [`CHANGELOG.md`](CHANGELOG.md) | Build history |

---

*Built as a solo AI-hackathon project — full-stack (Next.js + Spring Boot), with a deterministic decision engine and an LLM reasoning layer designed so every score stays explainable.*
