# CHANGELOG — Scholar Decision Intelligence

Build status board (maintained by the CTO after every milestone). Demo-critical path:
**Student Login → Explore → Leap Advisor → Live signals → Book → Decision Engine → AI Brief → Counsellor Workspace → end-to-end.**

## ✅ Completed
- Product blueprint — `TECHNICAL_BLUEPRINT.md`; Low-Level Design **v2** — `docs/LOW_LEVEL_DESIGN.md` (approved); repo scaffold.
- **Wave 1 — Foundations**: Spring Boot 3.3.5 (Java 17), 21 JPA entities, repos, DTOs, config; Next 14 + Tailwind + shadcn + framer-motion, premium palette (teal/paper, Sora + Plus Jakarta Sans), lib (apiClient/auth/types/hooks) + login + shell. `mvn compile` + `tsc` clean.
- **Wave 2 — Logic + seed + FE surfaces**: deterministic engine (tests), 3 AI tasks, 12 services, JWT + role gates, controllers, DataSeeder (15 students / 20 unis / chats) + live pre-warm. Student/Counsellor/Manager FE built. `tsc` clean.
- **Wave 3 — Integration**: FE↔BE wire contract aligned to `lib/types.ts`, verified live (curl shape assertions). Seeded logins `@sdi.demo`.
- **Wave 4 — Demo Magic** (FE): Live Intelligence Panel (animated) · mWeb-first advisor bottom-sheet · listing glow/reorder + `rankReason` · AI Brief "Preparing…"→reveal · "Why this recommendation?" · executive opportunity cards · `signals` digest seam.
- **Wave 6 — Backend intelligence**: `StudentProfile` extraction+digest · `OpportunityEngine` (IELTS/PTE/DET) · `ExpectationGapEngine` · `AlternativeUniEngine` · expanded `AiBrief` · `University.requiredExam`/`minScore`. **19 tests pass**.
- **Wave 7 — FE productionization** (a94f9df926c1b8074): Manager merged into Counsellor Workspace · **Profile Summary** + **Profile Fit** cards (renamed from "Expectation Gap"; derived score+confidence) · expanded AI Brief · **login credentials dropdown + email** · demo-gated persona switcher · clean student journey · animations. `tsc` + `next lint` clean. `Role`→STUDENT|COUNSELLOR.
- **Wave 8 — AI Gateway transport migration** (aaf1c49b679f0b281): dropped the Anthropic SDK; all 3 AI ops route through Leap's **internal OpenAI-compatible AI Gateway** (Qwen/vLLM) via provider-agnostic **`AiGatewayService`** (Spring WebClient; `AI_BASE_URL`/`AI_API_KEY`/`AI_MODEL`) + `ResponseNormalizer` (`<think>` strip) + resilience (timeout/retry/backoff) + `GET /api/ai/health`. Prompts/DTOs/`LlmInteraction` unchanged. **Compile + 19 tests + 3/3 live probes green.**
- **Env & secrets**: real key moved out of `.env.example` → `.env` + `backend/.env` (gitignored) + `backend/run.sh` loads env for `spring-boot:run` (Spring has no dotenv dependency).

## 🚧 In Progress
- ✅ **Wave 9 — Live bring-up + bug fixes** (this session):
  - **Empty-data root cause fixed**: `ConcernLevel` only accepted `"MED"`, so the model's `"MEDIUM"` crashed `advisorTurn` extraction → blank signals/profile/AI-Brief for most students. Now a lenient `@JsonCreator` (MED/MEDIUM/MODERATE/any-case → MEDIUM, unknown → null) + global Jackson enum tolerance (`ACCEPT_CASE_INSENSITIVE_ENUMS`, `READ_UNKNOWN_ENUM_VALUES_AS_NULL`). **Verified in the boot log: prewarm now `ok=true` for all ops, zero parse failures.**
  - **Insights 403 fixed**: `/manager/**` was MANAGER-only → counsellor got 403 on the Workspace "Insights" tab. Now `hasAnyRole(COUNSELLOR, FINANCE_COUNSELLOR, MANAGER)` (Manager view is owned by counsellors).
  - Backend relaunched → live Qwen prewarm repopulated all 15 students' journeys. **Verified**: 15/15 insights have engagement/concerns/profile; `/brief` 200 in 0.03s; `/manager/opportunities` 200 (403 gone); AI Briefs are real + actionable.
  - ✅ **New-user onboarding** (create-on-login): an unknown email now creates a **fresh STUDENT** (full 80-course catalog, empty advisor, no signals) instead of 404 → FE impersonating an old student. Profile builds live as they chat; assigned a counsellor so they surface in the workspace. FE login no longer fakes a session on failure (root cause of the "showed old student's data" bug). **Verified**: `test@email.com` → fresh "Test" student · 80-uni catalog · empty conversation · idempotent re-login · seeded users still resolve.
- ✅ **FE counsellor redesign** (ada8054619488c0ea): **Workspace master-detail** — duplicated Priority Queue removed; `/workspace` = searchable **student grid** (band/concern filters, scales to 100) → `/students/[id]`; Insights/Opportunities/Learning-Loop as aggregate tabs. **Readable brief** — `interpret.ts` turns raw signals into ranked "what to do before the call" guidance (e.g. *Visa HIGH → open on visa success rate*), plus a readiness-score explainer; bare meters demoted. `tsc` + lint clean.
- ✅ **In-browser production smoke**: login (dropdown + email) · counsellor **Workspace grid** + drill-in to `/students/[id]` · **Insights** loads for the counsellor (403 gone) · **student detail** reads as a real pre-call brief (readiness explainer + interpreted "how to approach" + profile / fit / alternatives + why + score breakdown) · **new sign-in** (`test@email.com`) flows through to the workspace · **console clean**. Fixed a revenue-unit bug: lakh values showed bare ("₹15") → new `formatLakhs` → **₹14.7L / ₹2.2L**.

## 🔜 Next / Pending (rough estimates)
| # | Task | Est. | Notes |
|---|---|---|---|
| ✅ | FE counsellor redesign (workspace grid + readable brief) | done | `tsc`+lint clean |
| ✅ | New-user create-on-login + live sign-in journeys | done | verified via curl |
| ✅ | Empty-data + Insights-403 fixes; 15/15 journeys in DB | done | verified |
| 1 | Full **in-browser** hero smoke (student → advisor → signals → book → counsellor brief) + new counsellor workspace render | **~15–20 min** | next; let prewarm finish (~3–5 min) first |
| 2 | New-student advisor **greeting** (empty chat → warm opener) + light polish | **~15 min** | nice-to-have for new sign-ins |
| 3 | Offline fallback safety-net (LAN gateway unreachable off-network) | **~20–30 min** | OPTIONAL — authored AI artifacts so the demo never hard-fails |
| 4 | Final premium polish + responsive/mWeb pass + console-clean check | **~20 min** | |

_Demo-blocking work is **done**; remaining is verification + polish (~1 hr, excl. optional #3)._
_⚠ After any backend restart, allow ~3–5 min for the seeded-student prewarm before demoing the counsellor side (new sign-ins are instant; they build live)._

## 🧭 Next tasks (queued)
- Seed enrichment: 10 visibly-distinct scenarios (high-intent · unrealistic-expectations · scholarship · budget-constrained · no-IELTS · high-backlogs · flexible · application-ready · visa-concern · undecided) + 40–60 universities (fees/QS/duration/exam/backlog-limit/scholarship/placement/ROI).
- Seeded counsellor outcomes feeding the Learning Loop (closed loop visible end-to-end).
- `ddl-auto=create-drop` wipes the DB on each restart — fine for demo; switch to migrations for any real persistence.
- Replace Spring's in-memory dev users / dev JWT secret before any non-demo use.

## 🛠 Environment (verified)
- JDK **17** · Maven 3.9 · Node 20 · **npm** (pnpm shim broken) · Docker + Compose (Postgres 16 `sdi/sdi/sdi`).
- **AI Gateway**: OpenAI-compatible, `AI_BASE_URL=http://192.168.3.252:8080/v1`, model `Qwen/Qwen3.6-35B-A3B`. Reachable from this machine (~0.13s). ⚠ LAN IP — unreachable if the demo runs on another network (see Pending #5).
- Run backend: `cd backend && ./run.sh` (loads `.env`). Frontend: `cd frontend && npm run dev`.

## Naming note
- The counsellor briefing artifact is **"AI Brief"** (`AiBrief` record / `/ai-brief` endpoint).
- "Profile Fit" (UI) = `ExpectationGap` (backend) — positive framing.

## ✅ Wave 10 — Demo prep & portfolio wrap-up (this session)
- **DB now persists across restarts**: `ddl-auto` switched `create-drop` → `update`; the seeder guards on `students.count() > 0`, so restarts no longer wipe the demo world.
- **All counsellors see all students**: `BriefService` reads the full roster (`findAll`) with null-safe per-student decision computation; new sign-ins surface in the workspace immediately. Default counsellor assigned on student creation.
- **Live walkthrough validated** end-to-end via the running app: registered a brand-new student, chatted with the Advisor, and confirmed the chat → profile extraction → AI Brief → decision score → counsellor queue loop all fire from two messages.
- **Product-review deck** added: [`docs/presentation.html`](docs/presentation.html) — self-contained 13-slide founder-level review (vector mockups, speaker notes, no external assets). Slide content mirrored in [`docs/PRESENTATION.md`](docs/PRESENTATION.md).
- **Docs refreshed for portfolio**: rewritten root `README.md` (story, architecture diagram, engine spec, screenshots), new `docs/README.md` index. Repo prepared to move to a personal GitHub for portfolio use.
