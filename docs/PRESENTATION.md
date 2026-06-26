# Scholar Decision Intelligence — Full Presentation

> End-to-end slide content. Every feature. Every detail. Ready to drop into any deck tool.

---

## THE PITCH (say this in the first 10 seconds)

> **"Every student who chats with our AI advisor automatically briefs their counsellor.
> By the time the counsellor picks up the phone, they already know the student's goals,
> blockers, talking points, and what to say first. No repeating. No cold calls. Ever."**

---

---

# PART 1 — THE PROBLEM

---

## SLIDE 1 — Title

**Headline:** Scholar Decision Intelligence
**Subline:** AI-powered student understanding for every counsellor, every call

---

## SLIDE 2 — The Market Reality

**Headline:** Study abroad counselling is broken at scale

**The numbers:**
- Average counsellor manages **40–60 active students** simultaneously
- Each student repeats their story **3–5 times** across touchpoints
- Counsellors spend **~40% of call time** re-collecting information they already asked before
- **1 in 3 students** drop off between first contact and booking because the experience felt generic

**The root cause:**
> Counsellors have no memory between touchpoints.
> Every call starts from zero.

---

## SLIDE 3 — What Counsellors Face Today

**Headline:** Before every call, a counsellor has: a name and a phone number

**Left column — What they need to know:**
- What countries / courses is the student targeting?
- What's their budget? Academic background?
- What's blocking them from moving forward?
- Have they taken IELTS? Do they have backlogs?
- What did they already discuss with the AI advisor?
- What should I NOT bring up?
- What's the right opening line?

**Right column — What they actually have:**
- Name: Aarav Sharma
- Phone: +91 98XXXXXXXX
- Email: aarav@...
- Stage: Application

**Bottom line:** Counsellors improvise every call. The best ones are great listeners. The product shouldn't require great listeners — it should make every counsellor a great counsellor.

---

---

# PART 2 — THE SOLUTION OVERVIEW

---

## SLIDE 4 — What Scholar Decision Intelligence Does

**Headline:** One AI loop. Student to counsellor. Automatic.

**The flow (left to right):**

```
Student explores universities
        ↓
Chats with Leap Advisor (AI)
        ↓
AI extracts signals, goals, blockers, profile
        ↓
Decision engine scores readiness (0–100)
        ↓
Claude generates the AI Brief
        ↓
Student books a session
        ↓
Counsellor opens a pre-written brief
        ↓
Call starts informed, not cold
        ↓
Counsellor records outcome
        ↓
Engine learns → next brief is sharper
```

**One sentence:** The student's AI conversation becomes the counsellor's preparation — automatically.

---

---

# PART 3 — STUDENT JOURNEY

---

## SLIDE 5 — The Student Experience: Explore

**Headline:** 40 universities. Filters. AI advisor. One page.

**What the student sees on `/explore`:**
- Full university catalog — 10 per country (USA, UK, Canada, Australia), 40 total
- 3-column card grid on desktop, clean cards with: university name, course, ranking, tuition fees, intake dates
- Filter bar: country, budget, course, degree level, intake
- Bookmark icon in header — live count of shortlisted universities
- **Floating "Ask Leap Advisor" button** — bottom-right, always accessible, never interrupting
- Compare tray — pick 2–3 universities for side-by-side comparison

**Key design decision:**
> The AI advisor never docks. It never takes up screen space the student didn't ask for.
> The listing breathes. The AI is a tool, not a panel.

---

## SLIDE 6 — The Leap Advisor (AI Conversation)

**Headline:** The advisor learns as the student explores

**How it works:**
- Student taps "Ask Leap Advisor" → panel opens (bottom-right on desktop, full sheet on mobile)
- Student types freely — questions, concerns, preferences
- The AI responds with specific, actionable answers — not generic chatbot text
- After every exchange, the student's understanding is updated server-side
- The university listing silently re-ranks to reflect what the AI just learned

**Aarav's actual conversation (seeded demo):**

| | |
|---|---|
| **Student** | "I've shortlisted 5 universities and paid my counselling fee. What's left before I apply?" |
| **Leap Advisor** | "You're in great shape. The remaining steps are finalising your SOP, confirming recommenders, and submitting — I can help line those up." |
| **Student** | "Great, I want to start the applications this week." |

**What just happened behind the scenes:**
The AI extracted:
- Shortlist status: finalised (5 universities)
- Payment: done
- Stage: Application
- Immediate goal: submit this week
- Gap: SOP + recommenders not started
- IELTS: not booked (flagged as product opportunity)

None of this was a form. It was a conversation.

---

## SLIDE 7 — The Idle Nudge

**Headline:** The advisor nudges students who haven't started chatting

**What happens:**
- If the student lands on the explore page and doesn't open the advisor within ~75 seconds
- The "Ask Leap Advisor" button buzzes gently (animated rotation)
- A speech bubble appears: *"Not sure what fits you best? Ask me anything to clear your doubts — I'm right here."*
- Dismissible with an X — no forced interaction
- Once the advisor is opened once, the nudge never fires again for that session

**Why it matters:**
Students who chat with the advisor produce 3× richer profiles for counsellors.
The nudge converts passive explorers into active conversations.

---

## SLIDE 8 — The Shortlist

**Headline:** Students collect their best options in one place

**What `/shortlist` shows:**
- Every university the student bookmarked while exploring
- Same card UI as the explore grid — familiar, no learning curve
- Live count badge in the header navigation (e.g. "5 saved")
- Actions on each card: Remove (un-shortlist) and Compare
- Breadcrumb back to Explore

**Student behaviour this enables:**
> The shortlist becomes a working document.
> Students return, remove weak options, and arrive at a booking with a clear list.
> When they book, the counsellor already has that list.

---

## SLIDE 9 — Compare Tray

**Headline:** Side-by-side comparison of up to 3 universities

**How it works:**
- Student toggles the compare icon on any card → university enters the Compare Tray
- Tray sits as a bottom bar showing all selected universities
- Maximum 3 at a time (cap enforced by the UI)
- Individual Remove and Clear All buttons
- Compare selection persists across the session and syncs to the counsellor side

**What it signals to the counsellor:**
When the counsellor opens a brief, they can see which universities the student was comparing. This tells them: "these are the two options they're torn between — address that in the call."

---

## SLIDE 10 — Booking a Counsellor

**Headline:** One tap to book — and the promise is made before they confirm

**What `/booking` shows:**
- Clean slot picker (dates + times in a grid)
- Before the student confirms, a highlighted card reads:
  > *"Booking instantly prepares an AI brief and a fresh readiness read for your counsellor. No repeating yourself."*
- Student selects a slot and confirms

**The promise at the moment of commitment:**
The product tells the student exactly what will happen. This isn't a booking confirmation — it's trust-building at the highest-intent moment in the funnel.

---

## SLIDE 11 — The Handoff Confirmation ← THE HERO MOMENT

**Headline:** The student is done. The counsellor is already prepared.

**What the student sees after booking:**

> ✅ **You're all set**
>
> Your session with **Neha Sharma** is confirmed.
> Your counsellor is being briefed by AI on everything you've explored.
>
> *No repeating yourself.*

**What just happened on the backend (invisible to the student):**
1. Booking created → AI Brief generation triggered
2. Decision engine computed readiness score
3. Claude wrote the full counsellor brief from the conversation
4. Brief available on the counsellor's dashboard before the call starts

**This is the product promise fulfilled.**
The student never has to explain themselves again.

---

---

# PART 4 — COUNSELLOR JOURNEY

---

## SLIDE 12 — The Daily Action Brief

**Headline:** Every morning, the AI has done the overnight work

**What `/brief` shows:**
- Personalised greeting: *"Good morning, Neha."*
- Headline: *"Yesterday 6 students interacted · AI flagged 8 needing attention"*
- A **ranked queue** of students who need action today
- Each queue card shows:
  - Student name
  - Readiness score + band (HOT / WARM / COOL / AT RISK)
  - Primary blocker (Financial / Documents / IELTS / Disengagement / etc.)
  - Recommended owner (Counsellor / Finance Counsellor)
  - Recommended channel (Call / WhatsApp)
  - Next best action (one line)
  - Link into the full AI Brief

**The ranking logic:**
- AT RISK students rise first (churn risk)
- HOT students ranked by readiness (close to converting)
- WARM and COOL follow
- Students with a clear blocker nudged up (actionable)

**What it replaces:**
> A 20-minute CRM review every morning.
> Every counsellor now starts with a ranked, reasoned call list — automatically.

---

## SLIDE 13 — The AI Brief (Full View)

**Headline:** Understand this student in under 2 minutes

**What the AI Brief contains (Aarav Sharma's real seeded brief):**

---

### 🔷 Student Snapshot *(the 5-second read)*
> "Application-ready CS master's applicant for the USA (8.7 CGPA, 45 LPA budget) — shortlist locked and fee paid; just needs a submission date and an IELTS booking."

---

### 🔷 Student Summary *(the 10-second read)*
> "Aarav has finalised five US CS universities, paid his counselling fee, and started his documents. He's decisive and high-intent — the conversation is about closing, not convincing."

---

### 🔷 Goals
- Get into a top US CS master's programme
- Become a software engineer at a top product company
- Submit applications this week

### 🔷 Main Concerns
- Wants to make sure nothing is missed before submitting
- Hasn't booked the IELTS yet

---

### 🔷 Recommended Opening *(what to say first)*
> *"Lead with momentum: 'You're in great shape — let's set your submission date and tie off the last two items.'"*

---

### 🔷 Things NOT to Repeat
- That his shortlist and fee are already done
- The generic list of application steps (he knows them)

---

### 🔷 Readiness: 88/100 · HOT
*Warm — close to converting. The risk is drift, not doubt. Set a concrete next step.*

### 🔷 Trust Level: High · 88
*Counsellor contact is valued — this student will respond well to direct guidance.*

---

### 🔷 Already Asked the AI
- "What's left before I apply?"

---

### ⏰ Prepared: 3 minutes ago

---

**Every section is automatically generated from the student's Advisor conversation.
No form. No intake questionnaire. Just a conversation that became a brief.**

---

## SLIDE 14 — Decision Intelligence

**Headline:** Not a score — a decision with reasoning

**What the Decision Intelligence panel contains (Aarav Sharma):**

---

### Readiness: **88 / 100**

Visual: arc gauge, nearly full, in success-green

---

### Band: **HOT**
*High readiness, close to committing. Act now — momentum is there.*

---

### Routing
- **Owner:** Counsellor
- **Channel:** Call

---

### Primary Blocker
**NONE** *(no blocker in the funnel)*
> "No blocker — fees paid, five universities shortlisted, documents started; the only gap is that the IELTS isn't booked yet."

---

### Why this recommendation? *(Claude's reasoning)*
> "Aarav is HOT with no real blocker: a decisive, well-resourced CS applicant who has paid and shortlisted. The risk is drift, not doubt, so the job is to convert momentum into a submitted application by setting a date and booking the pending IELTS."

---

### Talking Points
1. Acknowledge how far along he is: shortlist locked, fee paid, docs in motion
2. Lock a submission date this week and reverse-plan SOP + recommenders to it
3. Nudge the IELTS booking now so the score doesn't gate the application later
4. Confirm the two recommenders have what they need to submit on time

---

### Next Best Action
> "Set a concrete submission date with him on the call and assign each remaining item an owner + deadline."

---

### WhatsApp Draft *(ready to copy-paste)*
> "Hi Aarav, you're basically ready — shortlist locked and fee paid. Let's pick a submission date this week and knock out the SOP + IELTS booking. When are you free for a quick call?"

---

### Confidence: **90%**
*Engine + Claude both high confidence. Decision is well-supported.*

---

**The WhatsApp draft alone saves 3 minutes per student per day.
Across 50 students, that's 150 minutes — freed up every day, per counsellor.**

---

## SLIDE 15 — Advisor Profile Card

**Headline:** Academic profile extracted automatically from conversation

**What it contains (extracted from Aarav's chat — no form filled):**

| Field | Extracted Value |
|---|---|
| Graduation year | 2025 |
| Degree | B.Tech Computer Science |
| CGPA | 8.7 |
| Backlogs | 0 |
| Arrears | 0 |
| Budget | 45 LPA |
| Target country | USA |
| Target course | Computer Science |
| Intake | Fall 2026 |
| Career goal | Software Engineer at a top product company |
| Motivation | — *(not shared yet)* |
| English test | NONE booked |
| Flexibility | Set on the USA |
| Dream university | Stanford University |

**Why this matters:**
The counsellor sees a complete academic profile without ever running an intake form.
Missing fields are visible — Aarav hasn't shared his motivation. The counsellor knows to ask.

---

## SLIDE 16 — Profile Fit + Alternative Universities

**Headline:** The AI catches what the counsellor would miss

**Showing Anaya Verma** *(unrealistic expectations archetype)*

---

### Profile Fit: **38 / 100 — Needs Alignment**

*Arc gauge at 38%, warning orange.*

> "Worth gently aligning expectations with strong alternatives."

**The gap explained:**
> "Budget (18 LPA) is far below top-UK tuition (~40 LPA). Four academic backlogs sit above the comfortable norm for Oxford-level admissions. No IELTS taken yet."

---

### Flexibility Intelligence
- 🔒 **Rigid on UK** *(set on UK, won't consider other countries)*
- 🔒 **Strong Preferences** *(fixated on brand-name universities)*

*The AI parsed this from her free-text conversation. No dropdown selected.*

---

### Alternative Universities *(3 AI-selected suggestions)*

**Alternative 1:**
- University of Manchester — Business Analytics MSc
- *Why:* Strong analytics programme, more accessible for this profile, ~£18k/year (within reach with a loan)

**Alternative 2:**
- University of Warwick — Data Analytics MSc
- *Why:* QS-ranked, excellent placement record, lower entry bar than Oxbridge

**Alternative 3:**
- University of Leeds — Business Intelligence MSc
- *Why:* Merit scholarships available, IELTS prep still viable for Oct intake

---

**The AI identified that Anaya's shortlist is unrealistic.
The counsellor walks into the call with 3 better options ready.
They didn't have to figure this out themselves.**

---

## SLIDE 17 — Activity Timeline

**Headline:** Every touchpoint, in order

**What the Timeline shows:**
A scrollable history of every signal event for this student:

- `Day 1` — Registered / first explore session
- `Day 1` — Explored 12 universities (USA, Canada)
- `Day 2` — Chatted with Leap Advisor (3 turns)
- `Day 3` — Shortlisted 5 universities
- `Day 4` — Compared: MIT vs Stanford
- `Day 5` — Paid counselling fee
- `Day 6` — Chatted with Leap Advisor (1 turn — "What's left?")
- `Day 7` — Booked counsellor session — **AI Brief generated**

**The value:**
The counsellor can see the full arc before the call.
They know: "He's been thinking about this for 7 days, has been consistent, paid on day 5 — this is serious intent."

---

## SLIDE 18 — Outcome Recording + Learning Loop

**Headline:** The counsellor closes the loop — and the product gets smarter

**What happens when the counsellor records an outcome:**

The counsellor fills in the Outcome Form after the call:

| Outcome type | What the engine learns |
|---|---|
| **Paid** | Strong positive — confirms conversion intent. Future similar profiles scored higher. |
| **Booked** | Positive — momentum toward a decision. Pattern added to model. |
| **Blocker Confirmed** | Reinforces the flagged blocker's weight for this profile type. |
| **Blocker Wrong** | Recalibrates — this signal type down-weighted for this profile pattern. |
| **No Response** | Disengagement risk flagged. Future briefs surface re-engagement nudges earlier. |
| **Dropped** | Profile cluster updated — similar students flagged earlier in the funnel. |
| **Rescheduled** | Neutral — keeps the student in play. Momentum preserved. |

**The learning loop (visible in the Workspace):**

```
Counsellor acts  →  Records outcome  →  Engine re-weights  →  Sharper next brief
```

**What this means at scale:**
After 1,000 recorded outcomes, the Decision Engine knows that:
- "Finance blocker + IELTS not taken + 3 counsellor sessions = 72% conversion if loan counsellor takes over"
- "Ghosted after payment + no WhatsApp response = re-engage within 48h or 60% drop risk"

The product learns what actually converts. Not what looks good on paper.

---

---

# PART 5 — PRODUCT OPPORTUNITIES

---

## SLIDE 19 — Product Opportunities (Surfaced Automatically)

**Headline:** Every conversation reveals a Leap product fit — automatically

**What the Opportunities tab shows:**

---

### Product Opportunities *(surfaced from AI conversations)*

| Student | Opportunity | Why |
|---|---|---|
| Aarav Sharma | **IELTS Prep** | Hasn't booked IELTS — applying to US universities that require 7.0+ |
| Diya Patel | **Leap Finance Loan** | 18 LPA budget vs ~40 LPA US tuition — explicitly asking about loans |
| Myra Kapoor | **Leap Finance Scholarship Mapping** | Budget 15 LPA, can only proceed with strong scholarship funding |
| Ananya Iyer | **SOP Support** | Paid and shortlisted but hasn't started the SOP — stuck on documents |
| Reyansh Das | **IELTS Course** | Top-of-funnel, no IELTS taken, this is the sole blocker to progressing |

---

### Needs Follow-Up *(read from today's flagged students)*

| Student | Blocker | Action |
|---|---|---|
| Diya Patel | FINANCIAL | Loan / scholarship conversation |
| Myra Kapoor | FINANCIAL | Loan / scholarship conversation |
| Ananya Iyer | DOCUMENTS | Documents follow-up (SOP / transcripts) |
| Rohan Nair | DISENGAGEMENT | Re-engage before they go cold |
| Ishita Rao | DISENGAGEMENT | Re-engage before they go cold |

---

**These weren't manually identified.
They came out of conversations — automatically.
The product surfaces its own revenue.**

---

---

# PART 6 — MANAGER / AGGREGATE VIEW

---

## SLIDE 20 — Funnel Intelligence (Manager View)

**Headline:** The whole funnel visible — no manual reporting

**What `/workspace?tab=insights` shows:**

---

### Expected Conversion
- Projected conversion rate across active students
- Revenue opportunity at current pipeline health
- Trend vs last week

---

### Highest Intent Students
Top 5 students ranked by readiness — the ones closest to converting right now.

| Student | Readiness | Band | Next Step |
|---|---|---|---|
| Vihaan Bose | 90 | HOT | Submit today — fully ready |
| Aarav Sharma | 88 | HOT | Set submission date + IELTS |
| Saanvi Joshi | 72 | HOT | Visa document checklist call |
| Ananya Iyer | 70 | WARM | SOP first draft deadline |
| Vivaan Gupta | 62 | WARM | Backlog-aware shortlist rebuild |

---

### Financial Concern Distribution
*How many students have a financial blocker — and its severity*

| Concern level | Count |
|---|---|
| HIGH | 2 students (Diya, Myra) |
| MEDIUM | 4 students |
| LOW | 3 students |
| NONE | 6 students |

---

### Counsellor Load

| Counsellor | Students | HOT | AT RISK |
|---|---|---|---|
| Rahul Verma | 8 | 2 | 1 |
| Neha Sharma | 7 | 1 | 2 |
| Sameer Khan (Finance) | 2 | 0 | 0 |

---

### Drop-off Reasons *(from AI analysis)*
1. Disengagement after first session (3 students)
2. Budget concern not resolved (2 students)
3. Parents not convinced (1 student)
4. Ghosted after payment (1 student)

---

### Highest Revenue Opportunity
Students with high intent AND a product need:
- Aarav Sharma → IELTS booking (conversion likely)
- Diya Patel → Education loan (high-value product fit)
- Myra Kapoor → Scholarship mapping + loan

---

---

# PART 7 — WORKSPACE

---

## SLIDE 21 — The Counsellor Workspace

**Headline:** One hub for every student, every signal, every opportunity

**The 4 tabs in `/workspace`:**

| Tab | What it shows |
|---|---|
| **Students** | Searchable, filterable grid of all 15 students. Filter by readiness band (HOT / WARM / COOL / AT RISK) or concern type. Click any student → full AI Brief. |
| **Insights** | The Manager opportunity view — funnel, intent, revenue, concern distribution, counsellor load. |
| **Opportunities** | Product opportunities surfaced from conversations + students needing follow-up. |
| **Learning Loop** | Outcome history + what the engine learned from each one. |

**The Students grid shows at a glance:**
- Name + target country/course
- Readiness score + band badge
- Primary blocker chip
- Recommended channel (Call / WhatsApp)
- Next best action (one line)
- "Open Brief" link

---

---

# PART 8 — THE FULL FEATURE LIST

---

## SLIDE 22 — What's Built (Complete Feature Map)

**Student-facing:**
- ✅ University catalog — 40 universities, 10 per country (USA, UK, Canada, Australia), ~80 courses
- ✅ Filter bar — country, budget, course, degree level, intake
- ✅ University cards — name, ranking, tuition, intake, course details, actions
- ✅ Shortlist — bookmark universities, dedicated `/shortlist` page, live count badge in nav
- ✅ Compare tray — 2–3 university side-by-side comparison, remove + clear
- ✅ Leap Advisor — floating FAB, opens bottom-right panel (desktop) / bottom sheet (mobile)
- ✅ AI conversation — real LLM, specific responses, not a chatbot
- ✅ Live listing reaction — grid re-ranks after every advisor turn
- ✅ Idle nudge — buzz + speech bubble after 75s of no interaction
- ✅ Booking — slot picker, AI brief promise card, HandoffConfirmation
- ✅ Light theme enforced — consistent across student and counsellor

**Counsellor-facing:**
- ✅ Daily Action Brief — ranked queue, "AI flagged N needing attention", morning headline
- ✅ AI Brief — studentSnapshot, summary, goals, concerns, recommended opening, trust meter, readiness, things not to repeat, prepared timestamp
- ✅ Decision Intelligence — readiness score (0–100), band, owner, channel, blocker, reasoning, talking points, WhatsApp draft, confidence meter
- ✅ Advisor Profile Card — academic profile extracted automatically from conversation (degree, CGPA, backlogs, budget, career goal, IELTS status, dream university)
- ✅ Profile Fit — expectation gap level (HIGH/MEDIUM/LOW), animated gauge, explanation
- ✅ Flexibility Intelligence — parsed badges (Flexible on Country / Rigid on University / etc.)
- ✅ Alternative Universities — 3 AI-selected options with name, reason, fit rationale
- ✅ Activity Timeline — full chronological history of every student signal event
- ✅ Outcome Form — 7 outcome types, note field, feeds learning engine
- ✅ Regenerate — re-pull live decision snapshot at any time
- ✅ Workspace — 4-tab hub: Students grid, Insights, Opportunities, Learning Loop
- ✅ Students grid — searchable, filterable, all students, links to AI Brief

**Manager / Aggregate:**
- ✅ Expected conversion — pipeline health and projected revenue
- ✅ Highest intent students — top 5 by readiness
- ✅ Highest revenue opportunity — intent + product fit combined
- ✅ Financial concern distribution — severity breakdown across roster
- ✅ Counsellor load — student count + urgency per counsellor
- ✅ Drop-off reasons — AI analysis of why students are leaving the funnel
- ✅ Product opportunities — IELTS prep, loans, SOP, scholarship mapping surfaced automatically
- ✅ Needs follow-up — concrete next steps per student, derived from blocker type

**Intelligence engine:**
- ✅ 15 seeded student archetypes — each a distinct, real scenario
- ✅ Signal extraction — real Claude LLM, not hardcoded rules
- ✅ Decision Engine — deterministic readiness scoring (0–100) + band assignment
- ✅ AI Brief generation — live Claude output, every field authored by AI from conversation
- ✅ Learning loop — outcomes update signal weights, sharper next brief
- ✅ Pre-warm on boot — all 15 students briefed at startup with real AI calls
- ✅ Hybrid offline fallback — scripted briefs render if AI gateway is down

---

---

# PART 9 — BUSINESS IMPACT

---

## SLIDE 23 — The Business Case

**Headline:** Same counsellors. More conversions. Less churn.

| Metric | Before | With Scholar DI |
|---|---|---|
| Time spent re-collecting info per call | ~15 min | < 1 min |
| Counsellors who open a call cold | 100% | 0% |
| Students who repeat themselves | Every single one | None |
| Product opportunities spotted per week | Manual, ad hoc | Automatic, every conversation |
| Drop-off from disengagement | Invisible until too late | Flagged in the daily brief |
| Counsellor ramp-up time (new hire) | 3–6 weeks | Day 1 — AI Brief covers every student |

---

## SLIDE 24 — The Moat

**Headline:** Every call makes the product smarter

**Why this compounds:**
- Each recorded outcome tunes the Decision Engine's signal weights
- The engine learns which blockers actually prevent conversion (not just which ones appear)
- The product's recommendations get sharper the more it's used
- A competitor starting today starts with zero outcome history — this product has been learning since day one

**The loop that creates defensibility:**
```
More conversations → richer profiles → better briefs
→ more effective calls → more recorded outcomes
→ smarter engine → better briefs
```

---

## SLIDE 25 — Who Benefits

| Persona | What they get |
|---|---|
| **Student** | Feels heard. Never repeats. Counsellor already knows their situation. |
| **Counsellor** | Arrives prepared. Knows what to say. WhatsApp draft ready. Never starts from zero. |
| **Finance Counsellor** | Loan + scholarship opportunities routed automatically. No cold prospecting. |
| **Manager** | Full funnel visibility. Drop-off reasons. Counsellor load. Revenue pipeline. No manual reporting. |

---

---

# PART 10 — ARCHITECTURE (TECHNICAL SLIDE)

---

## SLIDE 26 — How It Works

**Headline:** Student signal to counsellor brief in under 10 seconds

**Stack:**
- **Frontend:** Next.js 14 (App Router), React, Tailwind, Framer Motion, TanStack Query, Radix UI
- **Backend:** Spring Boot 3, PostgreSQL, Java 21
- **AI:** OpenAI-compatible gateway (runs Qwen 3.5B / any LLM), Claude-authored briefs

**Data flow:**

```
Student action (explore / chat / shortlist / book)
        ↓
StudentInsight updated (signals, goals, blockers extracted by Claude)
        ↓
Decision Engine: deterministic 0–100 readiness score
        ↓
Claude: generates narrative reasoning + talking points + WhatsApp draft
        ↓
Claude: generates full AI Brief (snapshot → opening → alternatives)
        ↓
Counsellor: opens /brief → ranked queue → clicks student → reads brief
        ↓
Records outcome → SignalWeight table updated → engine re-scores
```

**No stored conversation transcripts exposed to counsellors.
The AI Brief is the distilled intelligence — not a raw dump.**

---

---

# PART 11 — DEMO STUDENTS (REFERENCE)

---

## SLIDE 27 — 15 Student Archetypes Seeded

Each student represents a real scenario counsellors face every day:

| # | Student | Scenario | Readiness | Band | Key Blocker |
|---|---|---|---|---|---|
| 1 | Aarav Sharma | Application ready, HOT | 88 | HOT | IELTS not booked |
| 2 | Diya Patel | Budget constrained | 62 | WARM | Financial |
| 3 | Kabir Mehta | Parents not convinced | 55 | WARM | Financial (value doubt) |
| 4 | Ananya Iyer | Documents pending | 70 | WARM | Documents (SOP) |
| 5 | Rohan Nair | Ghosting / disengaged | 25 | COOL | Disengagement |
| 6 | Ishita Rao | Second counselling drop | 38 | COOL | Financial (cost-sensitive) |
| 7 | Vivaan Gupta | High backlogs | 62 | WARM | Academic risk |
| 8 | Saanvi Joshi | Visa anxiety | 72 | HOT | Documents (visa) |
| 9 | Aditya Reddy | Needs more options | 50 | COOL | Course fit |
| 10 | Myra Kapoor | Scholarship seeker | 48 | COOL | Financial |
| 11 | Arjun Singh | Ghosted after payment | 58 | WARM | Documents |
| 12 | Tara Menon | Undecided country | 60 | WARM | Country decision |
| 13 | Reyansh Das | No IELTS / top-of-funnel | 30 | COOL | Disengagement |
| 14 | Anaya Verma | Unrealistic expectations | 58 | WARM | Expectations (LOW fit) |
| 15 | Vihaan Bose | Committed fast mover | 90 | HOT | None — submit today |

**Seeded logins (all password: `demo`):**

| Role | Email |
|---|---|
| Student (Primary demo) | `aarav.student@sdi.demo` |
| Student (Alt universities demo) | `anaya.student@sdi.demo` |
| Counsellor | `neha.counsellor@sdi.demo` |
| Counsellor | `rahul.counsellor@sdi.demo` |
| Finance Counsellor | `sameer.finance@sdi.demo` |

---

---

# CLOSING

---

## SLIDE 28 — Closing

**Headline:** Every counsellor. Every student. Always prepared.

**The three things to remember:**

1. **The student's conversation becomes the counsellor's brief — automatically.**
   No forms. No intake calls. No repeating.

2. **The counsellor arrives knowing: who the student is, what's blocking them, and what to say first.**
   Not a CRM row. A brief.

3. **Every call recorded makes the next brief sharper.**
   The product learns what converts. The moat grows.

---

**Built at the intersection of:**
- EdTech distribution (the counsellor workflow)
- AI intelligence (signal extraction + reasoning)
- FinTech hooks (IELTS prep, loans, scholarship mapping surface automatically)

---

> *Scholar Decision Intelligence — where every student conversation becomes counsellor intelligence.*
