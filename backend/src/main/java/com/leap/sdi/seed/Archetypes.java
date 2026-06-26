package com.leap.sdi.seed;

import com.leap.sdi.common.enums.ConcernLevel;
import com.leap.sdi.common.enums.LeadQuality;
import com.leap.sdi.common.enums.Stage;
import com.leap.sdi.dto.llm.StudentProfile;
import com.leap.sdi.seed.Archetype.ScriptedBrief;
import com.leap.sdi.seed.Archetype.ScriptedReasoning;
import com.leap.sdi.seed.Archetype.ScriptedSignals;
import com.leap.sdi.seed.Archetype.Turn;

import java.util.List;

/**
 * The 15 student stories (blueprint §6) → seeded archetypes with authored transcripts. The first
 * five are the lite-seed set. Each is a distinct, legible story with an expected engine outcome so
 * the demo reads cleanly. Transcript text + signal profiles are demo data (like the journey) — not
 * mocked reasoning; when an API key is present they are replaced by REAL Claude extraction.
 *
 * <p><b>HYBRID offline fallback:</b> each archetype also carries an authored {@link ScriptedReasoning}
 * and {@link ScriptedBrief} — the Claude-PROSE parts of the decision narrative and the counsellor AI
 * Brief. When NO {@code ANTHROPIC_API_KEY} is present, the seeder persists these (with the engine's
 * deterministic readiness/band/blocker/owner/channel/gap/opportunities) so the full counsellor
 * experience renders offline. When a key IS present, the live {@code reason} / {@code prepareMeeting}
 * calls overwrite them. This is authored seed DATA (like the transcripts/profiles), NOT mocked live
 * reasoning — the live advisor/decision path stays real Claude. The prose below is intentionally
 * aligned with each student's deterministic engine outcome (band/blocker/gap/opportunity) so the
 * offline brief is internally consistent.
 *
 * <p><b>10-scenario coverage</b> (each yields a visibly different ExpectationGap / opportunity /
 * brief): High intent ({@code high_intent_ready}), Unrealistic expectations
 * ({@code unrealistic_expectations}), Scholarship seeker ({@code scholarship_seeker}), Budget
 * constrained ({@code financial_concern}), No IELTS ({@code no_ielts}), High backlogs
 * ({@code high_backlogs}), Flexible ({@code needs_more_options}), Application ready
 * ({@code committed_fast_mover}), Visa concern ({@code visa_anxiety}), Undecided
 * ({@code undecided_country}). The remaining archetypes add funnel colour (family, documents,
 * disengagement, drop-off, ghosted-after-payment).
 */
public final class Archetypes {

    private Archetypes() {
    }

    private static final ConcernLevel N = ConcernLevel.NONE;
    private static final ConcernLevel LO = ConcernLevel.LOW;
    private static final ConcernLevel MED = ConcernLevel.MEDIUM;
    private static final ConcernLevel HI = ConcernLevel.HIGH;

    private static Turn u(String s) {
        return new Turn("USER", s);
    }

    private static Turn a(String s) {
        return new Turn("ASSISTANT", s);
    }

    private static ScriptedReasoning reasoning(String blockerEvidence, List<String> talkingPoints,
                                               String nextBestAction, String whatsappDraft,
                                               String reasoning, int confidence) {
        return new ScriptedReasoning(blockerEvidence, talkingPoints, nextBestAction, whatsappDraft,
                reasoning, confidence);
    }

    private static ScriptedBrief brief(String studentSnapshot, String conversationSummary,
                                       List<String> studentGoals, List<String> mainConcerns,
                                       String recommendedOpening, List<String> thingsNotToRepeat,
                                       List<String> talkingPoints, String nextBestAction,
                                       List<String> questionsAlreadyAsked) {
        return new ScriptedBrief(studentSnapshot, conversationSummary, studentGoals, mainConcerns,
                recommendedOpening, thingsNotToRepeat, talkingPoints, nextBestAction,
                questionsAlreadyAsked);
    }

    /** All 15 archetypes in demo order. */
    public static List<Archetype> all() {
        return List.of(
                highIntentReady(),
                financialConcern(),
                parentsNotConvinced(),
                documentPending(),
                ghosting(),
                secondCounsellingDrop(),
                highBacklogs(),
                visaAnxiety(),
                needsMoreOptions(),
                scholarshipSeeker(),
                ghostedAfterPayment(),
                undecidedCountry(),
                noIelts(),
                unrealisticExpectations(),
                committedFastMover()
        );
    }

    /** The lite-seed subset (5 students) for a fast dev loop. */
    public static List<Archetype> lite() {
        return all().subList(0, 5);
    }

    // 1 — High intent, ready to apply → HOT, NONE, Counsellor + Call. [Scenario: High intent]
    private static Archetype highIntentReady() {
        return new Archetype("high_intent_ready", "Aarav Sharma", "aarav.student@sdi.demo",
                "USA", "Computer Science", "MASTERS", 45,
                Stage.APPLICATION, LeadQuality.HOT,
                5, 7, 0, 3, 1, false, true, true, 9, 3, 3,
                new ScriptedSignals(false, N, LO, N, LO, N, N, "USA", "Computer Science",
                        88, 90, 88,
                        "Decisive CS master's applicant for the USA; shortlist finalised, fees paid, just needs the push to submit."),
                // Strong academics, 0 backlogs, englishTest NONE → the IELTS opportunity fires.
                // motivation left null (one missing field).
                new StudentProfile(2025, "B.Tech Computer Science", "8.7 CGPA", 0, 0, 45,
                        "USA", "Computer Science", "Fall 2026", "Software Engineer at a top product company",
                        null, "NONE", null, "Set on the USA", "Stanford University"),
                reasoning(
                        "No blocker in the funnel — fees paid, five universities shortlisted, documents started; the only gap is that the IELTS isn't booked yet.",
                        List.of("Acknowledge how far along he is: shortlist locked, fee paid, docs in motion.",
                                "Lock a submission date this week and reverse-plan SOP + recommenders to it.",
                                "Nudge the IELTS booking now so the score doesn't gate the application later.",
                                "Confirm the two recommenders have what they need to submit on time."),
                        "Set a concrete submission date with him on the call and assign each remaining item an owner + deadline.",
                        "Hi Aarav, you're basically ready — shortlist locked and fee paid. Let's pick a submission date this week and knock out the SOP + IELTS booking. When are you free for a quick call?",
                        "Aarav is HOT with no real blocker: a decisive, well-resourced CS applicant who has paid and shortlisted. The risk is drift, not doubt, so the job is to convert momentum into a submitted application by setting a date and booking the pending IELTS.",
                        90),
                brief(
                        "Application-ready CS master's applicant for the USA (8.7 CGPA, 45 LPA budget) — shortlist locked and fee paid; just needs a submission date and an IELTS booking.",
                        "Aarav has finalised five US CS universities, paid his counselling fee, and started his documents. He's decisive and high-intent — the conversation is about closing, not convincing.",
                        List.of("Get into a top US CS master's programme", "Become a software engineer at a top product company", "Submit applications this week"),
                        List.of("Wants to make sure nothing is missed before submitting", "Hasn't booked the IELTS yet"),
                        "Lead with momentum: \"You're in great shape — let's set your submission date and tie off the last two items.\"",
                        List.of("That his shortlist and fee are already done", "The generic list of application steps (he knows them)"),
                        List.of("Confirm a submission date this week", "Map SOP + recommenders to that date", "Book the IELTS now so it doesn't gate the timeline"),
                        "Agree a submission date and assign each remaining item an owner and deadline.",
                        List.of("What's left before I apply?")),
                List.of(
                        u("I've shortlisted 5 universities and paid my counselling fee. What's left before I apply?"),
                        a("You're in great shape. The remaining steps are finalising your SOP, confirming recommenders, and submitting — I can help line those up."),
                        u("Great, I want to start the applications this week.")));
    }

    // 2 — Financial concern / budget constrained → FINANCIAL, Finance counsellor + Call. [Scenario: Budget constrained]
    private static Archetype financialConcern() {
        return new Archetype("financial_concern", "Diya Patel", "diya.student@sdi.demo",
                "USA", "Data Science", "MASTERS", 30,
                Stage.COUNSELLING, LeadQuality.WARM,
                3, 4, 0, 1, 0, true, true, true, 7, 2, 2,
                new ScriptedSignals(true, HI, MED, LO, MED, N, N, "USA", "Data Science",
                        62, 55, 74,
                        "Strong intent for a US data-science master's but worried about affordability and ROI; actively asking about scholarships and loans."),
                // Budget (~18 LPA) is well below US tuition → budget gap + loan/scholarship.
                // intake left null (one missing field). englishTest taken (IELTS 6.5).
                new StudentProfile(2024, "B.Sc Statistics", "7.9 CGPA", 1, 1, 18,
                        "USA", "Data Science", null, "Data Scientist",
                        "Better pay and global exposure", "IELTS", "6.5", "Flexible on university for the right scholarship",
                        "Carnegie Mellon University"),
                reasoning(
                        "Affordability is the gate: an 18 LPA budget against ~38–52 LPA US tuition, and she's explicitly asking about scholarships and an education loan.",
                        List.of("Validate the ROI question with real cost-vs-salary numbers for US data science.",
                                "Walk through Leap Finance loan pre-qualification so the funding path is concrete.",
                                "Surface the most scholarship-friendly schools on her shortlist and a couple of more affordable alternatives.",
                                "Note her IELTS is 6.5 — flag that some shortlisted schools want ~7.0."),
                        "Hand to the finance counsellor for a loan + scholarship mapping call so the money question stops blocking her intent.",
                        "Hi Diya, great questions on cost and scholarships. Let's get you on a quick call with our finance counsellor to map the loan and the best-funded options for your budget. Does tomorrow work?",
                        "Diya has strong intent and engagement but a real budget gap (18 LPA vs US tuition), so FINANCIAL is the blocker and the finance counsellor should own the next step. Resolve the funding path — loan pre-qualification plus scholarship-friendly schools — and her readiness converts quickly.",
                        80),
                brief(
                        "High-intent US data-science applicant on a tight ~18 LPA budget — affordability/ROI is the gate; actively seeking scholarships and a loan.",
                        "Diya is keen on a US data-science master's and is engaged, but her budget is well below US tuition. She's asking directly about scholarships and education loans — money, not motivation, is the blocker.",
                        List.of("Master's in Data Science in the USA", "Become a Data Scientist with better pay and global exposure", "Fund the degree affordably via scholarship + loan"),
                        List.of("Whether the ROI justifies a ~40 LPA spend", "How much scholarship she can realistically get", "Whether Leap can help with an education loan"),
                        "Open on the money directly: \"Let's make the finances work — I'll map your loan options and the best-funded schools.\"",
                        List.of("That data-science ROI in the US is generally strong (already explained)", "That her shortlisted schools offer some merit aid (already mentioned)"),
                        List.of("Concrete loan pre-qualification via Leap Finance", "Rank her shortlist by scholarship friendliness", "Show 1–2 more affordable alternatives that still fit her goal"),
                        "Book a finance-counsellor call to pre-qualify the loan and finalise a funded shortlist.",
                        List.of("Is it worth it for the salary I'd get?", "Do I get scholarships?", "Can Leap help with an education loan?")),
                List.of(
                        u("These US programs are around 40 lakhs. Is it really worth it for the salary I'd get?"),
                        a("ROI varies by program and city. For data science in the US, median outcomes are strong, but it depends on your target role — a counsellor can map the cost against realistic salaries for you."),
                        u("Do I get scholarships? And can Leap help with an education loan?"),
                        a("Yes — several of your shortlisted schools offer merit aid, and loan pre-qualification is something our finance counsellor can walk you through.")));
    }

    // 3 — Parents not convinced → engine reads FINANCIAL (cost worry), Finance counsellor + Call.
    private static Archetype parentsNotConvinced() {
        return new Archetype("parents_not_convinced", "Kabir Mehta", "kabir.student@sdi.demo",
                "UK", "Business Analytics", "MASTERS", 35,
                Stage.SHORTLISTING, LeadQuality.WARM,
                2, 3, 1, 0, 0, false, false, false, 6, 1, 2,
                new ScriptedSignals(false, MED, MED, LO, MED, LO, LO, "UK", "Business Analytics",
                        55, 45, 62,
                        "Keen on a UK analytics master's but parents are unconvinced about safety and value; needs family alignment before committing."),
                // careerGoal + dreamUniversity left null (missing fields). englishTest NONE → IELTS prep.
                new StudentProfile(2025, "BBA", "72%", 0, 0, 35,
                        "UK", "Business Analytics", "Fall 2026", null,
                        "Career growth in analytics", "NONE", null, "Open to Canada too", null),
                reasoning(
                        "The cost-and-value worry is really a family-alignment issue: his parents aren't convinced it's worth sending him abroad, and the engine reads the value doubt as a financial concern.",
                        List.of("Offer a joint call that includes his parents — that's what actually unblocks family doubt.",
                                "Bring UK analytics outcome and placement data to make value concrete.",
                                "He's open to Canada too — frame a safer, more affordable Canada option as a fallback.",
                                "IELTS isn't taken yet; mention prep so it doesn't stall the timeline."),
                        "Schedule a counsellor call that includes his parents, anchored on outcome data, to get family buy-in before committing.",
                        "Hi Kabir, totally normal for parents to want reassurance. How about a short call together where we go through outcomes, safety and costs — would your parents join this week?",
                        "Kabir's intent is real but stalled on family buy-in, which surfaces as a cost/value concern. The unblock is a parent-inclusive call grounded in outcome data, plus a cheaper Canada fallback he's already open to.",
                        72),
                brief(
                        "Keen UK analytics applicant (35 LPA, open to Canada) stalled because his parents aren't convinced on value and safety — needs a family-inclusive conversation.",
                        "Kabir likes his UK business-analytics options but hasn't committed because his parents are unsure it's worth it. The doubt is about value and safety, not his own intent.",
                        List.of("Master's in Business Analytics in the UK", "Career growth in analytics", "Get his parents comfortable with the decision"),
                        List.of("Parents unconvinced it's worth studying abroad", "Safety and value of a UK degree", "Cost relative to outcomes"),
                        "Acknowledge the family angle first: \"Let's set up a call your parents can join and go through the outcomes together.\"",
                        List.of("That parental hesitation is common (already validated)", "The suggestion to include parents in a session (already raised)"),
                        List.of("A joint parent-inclusive call", "UK analytics placement + safety data", "A more affordable Canada fallback he's open to", "IELTS prep so the test doesn't stall things"),
                        "Book a counsellor call that includes his parents, with outcome data ready.",
                        List.of("Is it worth sending me abroad?")),
                List.of(
                        u("I like these UK programs but my parents aren't sure it's worth sending me abroad."),
                        a("That's very common. Concrete outcome data and a conversation that includes your parents usually helps — a counsellor can run a session with them."),
                        u("Yeah, a call with my parents might help.")));
    }

    // 4 — Document pending (SOP) → DOCUMENTS, Counsellor + WhatsApp.
    private static Archetype documentPending() {
        return new Archetype("document_pending", "Ananya Iyer", "ananya.student@sdi.demo",
                "Canada", "Mechanical Engineering", "MASTERS", 28,
                Stage.APPLICATION, LeadQuality.WARM,
                4, 5, 0, 0, 1, false, true, true, 6, 1, 2,
                new ScriptedSignals(false, LO, LO, MED, LO, N, N, "Canada", "Mechanical Engineering",
                        70, 65, 66,
                        "Paid and ready for Canada but stuck on documentation — SOP and transcripts pending; needs a checklist and nudge."),
                // englishTest taken (PTE-accepted Canada schools; IELTS 7.0 satisfies). flexibility + dreamUniversity null.
                new StudentProfile(2024, "B.Tech Mechanical Engineering", "8.1 CGPA", 0, 1, 28,
                        "Canada", "Mechanical Engineering", "Fall 2026", "Mechanical Design Engineer",
                        "Stable PR pathway in Canada", "IELTS", "7.0", null, null),
                reasoning(
                        "She's committed (paid, shortlist locked, in the application stage) but no documents are uploaded yet — the SOP is the bottleneck, not her intent.",
                        List.of("Share a concrete document checklist: SOP, LORs, transcripts, passport.",
                                "Break the SOP into a first-draft outline so it stops feeling daunting.",
                                "Set a date for the transcripts request from her university.",
                                "Reassure her the rest of her profile (8.1 CGPA, IELTS 7.0) is solid."),
                        "Send the document checklist on WhatsApp and set a deadline for the SOP first draft + transcripts request.",
                        "Hi Ananya, you're paid and shortlisted — now it's just documents. Sending a checklist; let's target an SOP first draft by the weekend and request your transcripts. I'll help with the SOP outline.",
                        "Ananya is application-ready with a strong, well-aligned profile; the only thing standing between her and submission is paperwork (SOP/transcripts). DOCUMENTS is the blocker, best nudged async on WhatsApp with a checklist and a first-draft deadline.",
                        78),
                brief(
                        "Application-ready Canada mechanical-engineering applicant (8.1 CGPA, IELTS 7.0) — paid and shortlisted, just stuck on documents (SOP/transcripts).",
                        "Ananya has paid and locked four Canadian universities and her expectations are realistic. She simply hasn't started her documents — the SOP is the bottleneck.",
                        List.of("Master's in Mechanical Engineering in Canada", "A stable PR pathway in Canada", "Submit her applications"),
                        List.of("Hasn't started the SOP", "Unsure which documents are needed"),
                        "Be practical: \"Your profile is strong — let's get the documents moving. Here's a checklist and an SOP outline.\"",
                        List.of("The full list of required documents (already shared)", "That the SOP is usually the bottleneck (already explained)"),
                        List.of("SOP first-draft outline and deadline", "Transcripts request from her university", "Confirm LORs and passport status"),
                        "Send the checklist and set an SOP first-draft + transcripts deadline.",
                        List.of("What documents do I need to submit?")),
                List.of(
                        u("I've paid and picked my colleges. What documents do I need to submit?"),
                        a("You'll need your SOP, LORs, transcripts, and passport. The SOP is usually the bottleneck — I can share a checklist and you can upload as you go."),
                        u("Okay, I haven't started the SOP yet.")));
    }

    // 5 — Low engagement / ghosting → AT_RISK/COOL, DISENGAGEMENT.
    private static Archetype ghosting() {
        return new Archetype("ghosting", "Rohan Nair", "rohan.student@sdi.demo",
                "Australia", "Information Technology", "MASTERS", 25,
                Stage.SHORTLISTING, LeadQuality.COOL,
                1, 1, 0, 0, 0, false, true, false, 2, 0, 1,
                new ScriptedSignals(false, LO, N, N, N, LO, N, "Australia", "Information Technology",
                        25, 20, 22,
                        "Booked a session but went quiet; minimal exploration and low engagement — at risk of dropping off."),
                // Sparse profile — barely shared anything (lots of missing fields, the realistic ghosting shape).
                new StudentProfile(null, null, null, null, null, null,
                        "Australia", "Information Technology", null, null,
                        null, "UNKNOWN", null, null, null),
                reasoning(
                        "Low engagement and stalled momentum — he booked a session but went quiet, has barely explored, and shared almost nothing about his profile.",
                        List.of("Re-open lightly — no pressure, just one helpful next step.",
                                "Offer to suggest 2–3 Australian IT programmes for his budget to restart exploration.",
                                "Ask one low-friction question (budget or intake) to learn anything about him.",
                                "Keep it short — long asks will lose him again."),
                        "A gentle re-engagement nudge with a concrete, low-effort offer (a couple of starter programme suggestions).",
                        "Hi Rohan, no rush at all — whenever you're ready I can line up a couple of Australian IT programmes that fit your budget so you've got a starting point. Want me to send them?",
                        "Rohan is disengaged: he booked but went quiet, with minimal exploration and an almost-empty profile. The blocker is DISENGAGEMENT, so the move is a light, low-friction re-engagement that offers value without demanding much, before any heavier counsellor push.",
                        58),
                brief(
                        "Top-of-funnel Australia IT enquiry who booked then went quiet — minimal exploration, almost no profile shared; disengagement risk.",
                        "Rohan booked a session but hasn't engaged since and has shared very little. He's at risk of dropping off — the goal is a gentle restart, not a hard sell.",
                        List.of("Explore IT master's options in Australia (early-stage)"),
                        List.of("Hasn't committed to anything yet", "Low engagement / went quiet"),
                        "Keep it warm and low-pressure: \"No rush — want me to line up a couple of options so you have a starting point?\"",
                        List.of("Pushing for a hard commitment", "Long forms or detailed questionnaires"),
                        List.of("Offer 2–3 starter IT programmes for his budget", "Ask one low-friction question to learn about him", "Reassure there's no pressure"),
                        "Send a light re-engagement message with a couple of concrete programme suggestions.",
                        List.of("(none — he only said he's \"just looking for now\")")),
                List.of(
                        u("just looking for now"),
                        a("No problem — whenever you're ready I can help you narrow down IT programs in Australia for your budget. Want me to suggest a couple to start?")));
    }

    // 6 — Second-counselling drop-off → COOL, engine reads FINANCIAL (cost-sensitive).
    private static Archetype secondCounsellingDrop() {
        return new Archetype("second_counselling_drop", "Ishita Rao", "ishita.student@sdi.demo",
                "UK", "Marketing", "MASTERS", 32,
                Stage.COUNSELLING, LeadQuality.COOL,
                2, 2, 1, 0, 0, false, true, true, 4, 1, 1,
                new ScriptedSignals(false, MED, MED, N, MED, LO, LO, "UK", "Marketing",
                        38, 30, 32,
                        "Attended one counselling session then lost momentum; lukewarm and needs re-engagement with a revised shortlist."),
                // careerGoal + intake null. englishTest NONE → IELTS prep.
                new StudentProfile(2023, "BBA Marketing", "68%", 2, 2, 32,
                        "UK", "Marketing", null, null,
                        "Break into international brand marketing", "NONE", null, "Cost-sensitive, open on universities", null),
                reasoning(
                        "She attended once then cooled off, and the recurring theme is cost — she's cost-sensitive and unsure, so the engine reads affordability as the live concern.",
                        List.of("Reconnect warmly and acknowledge the gap since her last session.",
                                "Lead with cost: rebuild a budget-fit UK marketing shortlist.",
                                "Offer cheaper, similarly-ranked alternatives to ease the cost worry.",
                                "Flag IELTS prep since the test isn't done and could stall her again."),
                        "Re-engage with a cost-first revised shortlist and a finance-counsellor conversation to address affordability.",
                        "Hi Ishita, picking up where we left off — let me refresh your UK marketing shortlist around your budget so cost feels manageable. Want me to send a cost-friendly set to look at?",
                        "Ishita lost momentum after one session and is lukewarm, with cost as the sticking point. The path back is a budget-first revised shortlist plus affordable alternatives, owned with a finance lens, before she drifts further.",
                        66),
                brief(
                        "Lukewarm UK marketing applicant (cost-sensitive, 32 LPA) who attended once then cooled off — needs a budget-first re-engagement.",
                        "Ishita had a counselling session a while back but lost momentum. She's cost-sensitive and unsure about priorities — re-engaging her around affordability is the way back in.",
                        List.of("Master's in Marketing in the UK", "Break into international brand marketing", "Find options that fit a tight budget"),
                        List.of("Cost / affordability", "Lost momentum since the last session", "Unsure what to prioritise"),
                        "Re-open gently and lead with cost: \"Let's refresh your shortlist around your budget so it feels doable.\"",
                        List.of("That she had a session before (acknowledge, don't dwell)", "Re-asking what she wants from scratch (she said cost matters)"),
                        List.of("A budget-fit revised UK marketing shortlist", "Cheaper, similarly-ranked alternatives", "IELTS prep so the test doesn't stall her"),
                        "Send a cost-friendly revised shortlist and offer a finance-aware call.",
                        List.of("Haven't done much since the last call — where do I start?")),
                List.of(
                        u("I had a counselling call a while back but haven't done much since."),
                        a("Let's pick it back up. If your priorities have shifted, I can refresh your shortlist — what matters most now: cost, ranking, or location?"),
                        u("Not sure honestly, maybe cost.")));
    }

    // 7 — High backlogs → admissions risk vs competitive US shortlist. [Scenario: High backlogs]
    private static Archetype highBacklogs() {
        return new Archetype("high_backlogs", "Vivaan Gupta", "vivaan.student@sdi.demo",
                "USA", "Electrical Engineering", "MASTERS", 40,
                Stage.APPLICATION, LeadQuality.WARM,
                4, 5, 0, 1, 1, false, true, true, 7, 2, 2,
                new ScriptedSignals(false, MED, MED, MED, LO, N, MED, "USA", "Electrical Engineering",
                        62, 55, 58,
                        "Set on a US EE master's but carrying several academic backlogs that worry him against competitive university norms; needs a realistic, backlog-aware shortlist."),
                // 5 backlogs (>3) against competitive US shortlist → backlog penalty in the gap.
                // englishTest taken (IELTS 6.5 — below the 7.0 US bar → IELTS prep). dreamUniversity null.
                new StudentProfile(2024, "B.Tech Electrical Engineering", "6.8 CGPA", 5, 0, 40,
                        "USA", "Electrical Engineering", "Fall 2026", "Power Systems Engineer",
                        "Strong US masters to reset an average undergrad record", "IELTS", "6.5",
                        "Set on the USA", null),
                reasoning(
                        "Five academic backlogs sit above the comfortable norm for his competitive US shortlist — that admissions risk, plus an IELTS at 6.5 (below the ~7.0 bar), is the real concern.",
                        List.of("Address backlogs head-on: explain how US EE admissions weigh them and how to frame them.",
                                "Re-balance the shortlist toward programmes more forgiving of backlogs.",
                                "Push the IELTS from 6.5 toward 7.0 so it isn't a second strike.",
                                "Use his SOP to contextualise the backlogs with a clear upward story."),
                        "Build a realistic, backlog-aware shortlist with the counsellor and shore up the IELTS before applying.",
                        "Hi Vivaan, your intent is solid — let's make the shortlist backlog-aware so your applications land. We'll also nudge your IELTS toward 7.0. Free for a quick call to re-balance the list?",
                        "Vivaan is committed (paid, in application stage) but carries five backlogs against a competitive US shortlist and an IELTS below the bar, so his expectations need re-grounding. The job is a realistic, backlog-aware shortlist plus an IELTS bump, framed honestly so he applies where he can actually convert.",
                        74),
                brief(
                        "Committed US EE applicant (40 LPA) with 5 academic backlogs and IELTS 6.5 against a competitive shortlist — expectations need a backlog-aware reset.",
                        "Vivaan is set on a US electrical-engineering master's and has paid, but his five backlogs are above the norm for the competitive universities he's targeting, and his IELTS is below the bar. He's anxious it'll hurt his chances.",
                        List.of("Master's in Electrical Engineering in the USA", "Become a Power Systems Engineer", "Use a strong US master's to offset an average undergrad record"),
                        List.of("Several academic backlogs vs competitive admission norms", "IELTS at 6.5, below the ~7.0 bar", "Whether his applications will be competitive"),
                        "Be honest and constructive: \"Let's make your shortlist backlog-aware so your applications convert, and lift the IELTS.\"",
                        List.of("That backlogs are automatically disqualifying (they're not — framing matters)", "Generic 'just apply' encouragement"),
                        List.of("How US EE admissions weigh backlogs and how to frame them in the SOP", "A re-balanced, backlog-forgiving shortlist", "An IELTS plan from 6.5 toward 7.0"),
                        "Re-balance the shortlist to be backlog-aware and set an IELTS improvement plan.",
                        List.of("Will my backlogs hurt my chances?")),
                List.of(
                        u("I have a few backlogs from my B.Tech. Will that hurt my chances at these US universities?"),
                        a("Backlogs matter less than people fear if the rest of the profile is strong and the SOP frames them well — but for very competitive schools it helps to balance your list. A counsellor can build a backlog-aware shortlist with you."),
                        u("Okay, I'd rather apply where I actually have a good shot.")));
    }

    // 8 — Visa/post-offer anxiety → DOCUMENTS (visa), Counsellor. [Scenario: Visa concern]
    private static Archetype visaAnxiety() {
        return new Archetype("visa_anxiety", "Saanvi Joshi", "saanvi.student@sdi.demo",
                "Canada", "Public Health", "MASTERS", 33,
                Stage.APPLICATION, LeadQuality.HOT,
                4, 5, 0, 2, 1, true, true, true, 6, 1, 2,
                new ScriptedSignals(false, LO, LO, HI, LO, N, N, "Canada", "Public Health",
                        72, 68, 70,
                        "Close to an offer for Canada but anxious about the visa timeline and process; needs reassurance and the next document."),
                // backlogs + flexibility null. englishTest taken (IELTS 7.5 — well satisfied → no test-prep op).
                new StudentProfile(2023, "MBBS", "75%", null, 1, 33,
                        "Canada", "Public Health", "Fall 2026", "Public Health Policy specialist",
                        "Work on global health systems", "IELTS", "7.5", null, "University of Toronto"),
                reasoning(
                        "Her one acute worry is the Canada study visa — timeline and rejection risk — even though her profile and finances are in good shape; the engine reads this visa/process anxiety as a documentation blocker.",
                        List.of("Walk her through the exact study-visa timeline for her intake to defuse the anxiety.",
                                "Give her a clear visa document checklist and proof-of-funds expectations.",
                                "Reassure with approval-rate context for complete, well-prepared applications.",
                                "Confirm her offer-stage next step so the process feels in-hand."),
                        "Counsellor call to lay out the visa timeline + document checklist and reassure her with concrete approval context.",
                        "Hi Saanvi, the visa feels scary but with complete documents the approval rate is high. Let's get on a call and I'll walk you through the exact timeline and the document checklist for your intake. When suits you?",
                        "Saanvi is HOT with realistic expectations and strong finances; her only blocker is visa/process anxiety as she nears an offer. The reassurance-plus-checklist conversation (timeline, proof of funds, approval context) converts that anxiety into a confident next step.",
                        80),
                brief(
                        "Offer-stage Canada public-health applicant (IELTS 7.5, financing in place) — strong profile, but anxious about the study-visa timeline and rejection risk.",
                        "Saanvi is close to an offer for Canada and her profile and funding are solid. Her one real worry is the study visa — the timeline and the chance of delay or rejection.",
                        List.of("Master's in Public Health in Canada", "Become a public-health policy specialist", "Get the study visa approved without delays"),
                        List.of("Visa timeline and possible delay", "Fear of visa rejection", "What document comes next"),
                        "Reassure first: \"With complete documents the approval rate is high — let me walk you through the exact timeline.\"",
                        List.of("That visa anxiety is normal (already validated)", "That approval rates are high with complete docs (already mentioned)"),
                        List.of("The exact study-visa timeline for her intake", "Visa document checklist + proof-of-funds", "Her offer-stage next step"),
                        "Book a call to walk through the visa timeline and document checklist.",
                        List.of("What if my study visa gets delayed or rejected?")),
                List.of(
                        u("I'm worried about the Canada study visa — what if it gets delayed or rejected?"),
                        a("Visa anxiety is normal. With complete documents and a clear financial plan, approval rates are high. A counsellor can walk you through the exact timeline for your intake."),
                        u("That would really help, the timeline scares me.")));
    }

    // 9 — Needs more options / flexible → COURSE_FIT, Counsellor + WhatsApp. [Scenario: Flexible]
    private static Archetype needsMoreOptions() {
        return new Archetype("needs_more_options", "Aditya Reddy", "aditya.student@sdi.demo",
                "Australia", "Finance", "MASTERS", 30,
                Stage.SHORTLISTING, LeadQuality.COOL,
                1, 2, 3, 0, 0, false, false, false, 8, 2, 3,
                new ScriptedSignals(false, MED, MED, N, MED, LO, HI, "Australia", "Finance",
                        50, 42, 58,
                        "Browsing finance programs but removing more than keeping — current options aren't fitting; flexible and open on country, needs a better-matched shortlist."),
                // flexibility explicit ("open" on country) → alternatives fire. graduationYear + dreamUniversity null.
                new StudentProfile(null, "B.Com", "70%", 1, 0, 30,
                        "Australia", "Finance", "Fall 2026", "Investment analyst with strong placements",
                        "Strong job market and placements", "DET", "110", "Flexible and open on country", null),
                reasoning(
                        "He's removed more colleges than he's kept — the current finance options aren't landing, so course/programme fit is the blocker; he's flexible and open on country, which widens the fix.",
                        List.of("Pin down his real priority: placements over ranking, he says.",
                                "Serve a fresh, placement-led finance shortlist that fits 30 LPA.",
                                "Use his country-flexibility to surface better-value options beyond Australia.",
                                "Confirm his DET score (110) is fine and which schools accept it."),
                        "Send a re-matched, placement-first finance shortlist on WhatsApp that uses his openness on country to improve fit.",
                        "Hi Aditya, hearing you — these aren't the right fit. Let me send a fresh finance shortlist built around strong placements and your budget, including a few outside Australia since you're open. Take a look?",
                        "Aditya keeps removing options because fit is off (COURSE_FIT), but he's explicitly flexible on country, so alternatives are in play. A placement-led, budget-aware re-match across countries is the fastest way to give him a list he'll actually keep.",
                        66),
                brief(
                        "Flexible, open-on-country finance applicant (30 LPA) removing more than he keeps — needs a placement-led, better-matched shortlist.",
                        "Aditya is browsing finance programmes but removing most of them — the current options aren't fitting. He's flexible and open on country, and prioritises strong placements over ranking.",
                        List.of("Master's in Finance", "Become an investment analyst with strong placements", "Find options that actually fit (open on country)"),
                        List.of("Current options don't feel right", "Programmes seem too expensive", "Wants strong placements"),
                        "Lead with fit: \"Let's tighten this around placements and your budget — and use your flexibility on country to widen the field.\"",
                        List.of("Asking what he's optimising for (he said placements + cost)", "Re-pitching the options he already removed"),
                        List.of("A placement-first finance shortlist within budget", "Better-value alternatives beyond Australia (he's flexible)", "Confirm DET-accepting schools"),
                        "Send a re-matched, placement-led shortlist that uses his country flexibility.",
                        List.of("Why don't these finance programs feel right?")),
                List.of(
                        u("None of these finance programs feel right for me."),
                        a("Let's tighten the fit. If you tell me whether you're optimising for ranking, fees, or job market, I can serve a fresh set that matches better."),
                        u("I want strong placements but these seem too expensive.")));
    }

    // 10 — Scholarship-seeker → FINANCIAL, Finance counsellor + Call, LOW gap. [Scenario: Scholarship seeker]
    private static Archetype scholarshipSeeker() {
        return new Archetype("scholarship_seeker", "Myra Kapoor", "myra.student@sdi.demo",
                "UK", "Economics", "MASTERS", 22,
                Stage.SHORTLISTING, LeadQuality.COOL,
                2, 3, 1, 0, 0, false, false, false, 7, 2, 2,
                new ScriptedSignals(true, HI, MED, LO, MED, LO, LO, "UK", "Economics",
                        48, 40, 60,
                        "Strongly scholarship-driven for a UK economics master's; affordability is the gating concern."),
                // Budget (~15 LPA) well below UK tuition → LOW gap (scholarship/loan + alternatives).
                // englishTest NONE → IELTS prep. intake null.
                new StudentProfile(2025, "B.A Economics", "8.0 CGPA", 0, 0, 15,
                        "UK", "Economics", null, "Economist / policy researcher",
                        "Funding is everything — needs scholarships", "NONE", null, "Flexible on university for funding", null),
                reasoning(
                        "Funding is the whole decision for her: a 15 LPA budget against ~38–41 LPA UK tuition means she can only go on a strong scholarship — affordability is the gating blocker.",
                        List.of("Rank her shortlist purely by scholarship generosity for her profile.",
                                "Show realistic merit-aid amounts and the eligibility bar (8.0 CGPA helps).",
                                "Surface cheaper UK alternatives that narrow the funding gap.",
                                "Pair it with loan pre-qualification so any shortfall is covered; note IELTS is pending."),
                        "Finance-counsellor call to map the most scholarship-friendly options and a loan backstop for the funding gap.",
                        "Hi Myra, funding-first is the right approach. Let me get you on a call with our finance counsellor to rank the most scholarship-friendly UK economics programmes and cover any gap with a loan. Does this week work?",
                        "Myra's budget is far below UK tuition, so her expectation gap is LOW and funding is the gate (FINANCIAL). Because she's flexible on university for funding, scholarship-friendly alternatives plus a loan backstop are exactly the unblock — owned by the finance counsellor.",
                        78),
                brief(
                        "Scholarship-driven UK economics applicant on a ~15 LPA budget (8.0 CGPA, flexible on university) — can only go with strong funding; expectations currently unrealistic without aid.",
                        "Myra wants a UK economics master's but is explicit that funding is everything — her budget is well below UK tuition. She's flexible on university for the right scholarship.",
                        List.of("Master's in Economics in the UK", "Become an economist / policy researcher", "Secure enough scholarship + loan to make it affordable"),
                        List.of("Affordability — budget far below tuition", "Whether she'll get a meaningful scholarship", "Which programmes fund the most"),
                        "Open on funding: \"Let's build this around the money — I'll rank the best-funded options and a loan backstop.\"",
                        List.of("That several UK schools offer merit aid (already mentioned)", "That scholarship amounts depend on profile (already explained)"),
                        List.of("A scholarship-ranked UK economics shortlist", "Realistic merit-aid amounts for her 8.0 CGPA", "Cheaper alternatives + a loan backstop", "IELTS prep (test not taken)"),
                        "Book a finance-counsellor call to map scholarships and a loan backstop.",
                        List.of("Which UK economics programs fund the most?")),
                List.of(
                        u("I can only go if I get a good scholarship. Which UK economics programs fund the most?"),
                        a("Several UK schools offer merit scholarships for economics — the amount depends on your profile. I can highlight the most scholarship-friendly options for your budget."),
                        u("Please do, funding is everything for me.")));
    }

    // 11 — Ghosted after payment → DOCUMENTS (committed, no docs), Counsellor + WhatsApp.
    private static Archetype ghostedAfterPayment() {
        return new Archetype("ghosted_after_payment", "Arjun Singh", "arjun.student@sdi.demo",
                "USA", "Mechanical Engineering", "MASTERS", 38,
                Stage.COUNSELLING, LeadQuality.WARM,
                3, 4, 0, 0, 1, false, true, true, 5, 1, 1,
                new ScriptedSignals(false, LO, LO, N, LO, N, N, "USA", "Mechanical Engineering",
                        58, 50, 40,
                        "Paid but went silent afterward; needs a welcome-back nudge to rebuild momentum."),
                // motivation + intake null. englishTest taken (IELTS 6.5 — below US 7.0 → IELTS prep).
                new StudentProfile(2024, "B.E Mechanical", "7.4 CGPA", 1, 0, 38,
                        "USA", "Mechanical Engineering", null, "Automotive R&D Engineer",
                        null, "IELTS", "6.5", "Set on the USA", null),
                reasoning(
                        "He's committed — he paid the fee — but then went silent and hasn't uploaded any documents; the lapse plus zero documents reads as the DOCUMENTS step stalling, not lost interest.",
                        List.of("Welcome him back and frame the paid fee as progress already made.",
                                "Recap exactly where he left off so it feels easy to resume.",
                                "Give the immediate next document step (start the SOP).",
                                "Mention IELTS at 6.5 is under the US bar — plan a small bump."),
                        "A welcome-back nudge that recaps his shortlist and assigns the first concrete document step.",
                        "Hi Arjun, welcome back! You've already paid, so you're ahead — let me recap your shortlist and the very next step (the SOP). Want me to send that so you can pick up easily?",
                        "Arjun paid then ghosted and has no documents uploaded, so the live blocker is DOCUMENTS with a re-engagement flavour. A warm welcome-back that recaps his progress and hands him one concrete next step is the lightest path to restart momentum.",
                        72),
                brief(
                        "US mechanical-engineering applicant (38 LPA) who paid then went silent with no documents uploaded — needs a welcome-back nudge and a clear next step.",
                        "Arjun paid his fee a few weeks ago but hasn't continued and has uploaded nothing. He hasn't lost interest so much as lost momentum — the documents step has stalled.",
                        List.of("Master's in Mechanical Engineering in the USA", "Become an Automotive R&D Engineer", "Turn his payment into progress"),
                        List.of("Lost momentum after paying", "Hasn't started documents", "Needs reminding where he was"),
                        "Welcome him back warmly: \"You're already ahead — let's recap and take the next small step.\"",
                        List.of("That he's already paid (use it as encouragement, don't re-explain)", "A full re-onboarding from scratch"),
                        List.of("Recap his shortlist and where he paused", "The immediate next document step (SOP)", "A small IELTS bump from 6.5 toward 7.0"),
                        "Send a welcome-back recap and assign the first document step.",
                        List.of("Where was I / what's next after paying?")),
                List.of(
                        u("I paid the fee a few weeks ago but haven't continued."),
                        a("Welcome back! You're already ahead — let's turn that payment into progress. Want me to recap your shortlist and the next step?"),
                        u("Sure, remind me where I was.")));
    }

    // 12 — Hot but undecided country → COUNTRY, Counsellor + Call. [Scenario: Undecided]
    private static Archetype undecidedCountry() {
        return new Archetype("undecided_country", "Tara Menon", "tara.student@sdi.demo",
                "USA", "Computer Science", "MASTERS", 42,
                Stage.EXPLORING, LeadQuality.WARM,
                2, 4, 1, 0, 0, false, false, false, 9, 3, 3,
                new ScriptedSignals(false, MED, MED, MED, MED, HI, LO, "USA", "Computer Science",
                        60, 48, 66,
                        "High intent for a CS master's but torn between the US, Canada, and the UK; destination is the main blocker."),
                // Country-flexible by definition (undecided) → alternatives span countries. backlogs + dreamUniversity null.
                new StudentProfile(2025, "B.Tech CSE", "8.3 CGPA", null, 0, 42,
                        "USA", "Computer Science", "Fall 2026", "Machine Learning Engineer",
                        "Best long-term career and settlement options", "IELTS", "7.0",
                        "Open and flexible across the US, Canada and UK", null),
                reasoning(
                        "Her intent is high but she can't choose a country — she's actively torn between the US, Canada and the UK, so destination is the single thing blocking her from progressing.",
                        List.of("Run a side-by-side of US vs Canada vs UK on cost, post-study work and settlement.",
                                "Anchor the comparison to her real priority: long-term career and settlement.",
                                "Once a country is chosen, immediately convert into a shortlist to keep momentum.",
                                "Her IELTS 7.0 already opens all three — reassure that nothing's blocked academically."),
                        "A counsellor call running a tailored country comparison, then convert the choice straight into a shortlist.",
                        "Hi Tara, the US/Canada/UK call is the big one — let's do a side-by-side on cost, work rights and settlement tailored to your goals, then lock a shortlist. Free for a quick call this week?",
                        "Tara is engaged and capable (8.3 CGPA, IELTS 7.0) but stuck on country choice (COUNTRY), which holds up everything downstream. A human, persuasive comparison call that ends in a chosen country and an immediate shortlist is what moves her forward.",
                        78),
                brief(
                        "High-intent CS applicant (8.3 CGPA, IELTS 7.0, 42 LPA) torn between the US, Canada and the UK — destination choice is the blocker, profile is strong.",
                        "Tara wants a CS master's and is engaged, but she can't decide between the US, Canada and the UK. Her academics and test are strong — the only thing holding her up is the country decision.",
                        List.of("Master's in Computer Science abroad", "Become a Machine Learning Engineer", "Pick the country with the best long-term career + settlement"),
                        List.of("Can't choose between US, Canada and UK", "Cost vs post-study work vs settlement trade-offs"),
                        "Tackle the decision: \"Let's do a side-by-side of the three on the things you care about, then lock a shortlist.\"",
                        List.of("That all three have pros and cons (already acknowledged)", "That it comes down to cost/work/settlement (already framed)"),
                        List.of("A tailored US vs Canada vs UK comparison", "Anchor on career + settlement priorities", "Convert the choice into a shortlist on the call"),
                        "Run a country-comparison call and convert the choice into a shortlist.",
                        List.of("Which of US, Canada, UK is best for CS?")),
                List.of(
                        u("I can't decide between the US, Canada, and the UK for CS. They all have pros and cons."),
                        a("They really do — it comes down to cost, post-study work options, and where you'd want to settle. A counsellor can run a side-by-side tailored to your priorities."),
                        u("That comparison would help me commit.")));
    }

    // 13 — No IELTS / top-of-funnel test-prepper → DISENGAGEMENT, IELTS opportunity headline. [Scenario: No IELTS]
    private static Archetype noIelts() {
        return new Archetype("no_ielts", "Reyansh Das", "reyansh.student@sdi.demo",
                "Australia", "Information Technology", "MASTERS", 26,
                Stage.EXPLORING, LeadQuality.COOL,
                0, 1, 0, 0, 0, false, false, false, 3, 0, 1,
                new ScriptedSignals(false, LO, N, N, N, N, N, "Australia", "Information Technology",
                        30, 28, 26,
                        "Top of funnel and set on Australia, but blocked on the English test — hasn't taken IELTS yet, so not progressing to shortlisting."),
                // englishTest NONE (not taken) → IELTS prep is the headline opportunity. careerGoal + dreamUniversity null.
                new StudentProfile(2025, "BCA", "73%", 0, 0, 26,
                        "Australia", "Information Technology", "Fall 2026", null,
                        "Wants an Australian IT degree and PR", "NONE", null, "Set on Australia", null),
                reasoning(
                        "He's set on Australia but stalled at the very start because he hasn't taken the IELTS — with no test booked he isn't shortlisting or progressing, so momentum (not doubt) is the blocker.",
                        List.of("Make the IELTS the unlock: a clear prep plan turns waiting into progress.",
                                "Point him to Leap's IELTS course so prep is structured, not vague.",
                                "Suggest picking 2–3 Australian IT targets now to give the prep a purpose.",
                                "Keep it light — he's early and disengages under pressure."),
                        "Get him an IELTS prep plan (Leap IELTS) and 2–3 Australian IT target programmes so prep has a goal.",
                        "Hi Reyansh, the IELTS is the one thing in your way — once that's underway everything opens up. Want me to share Leap's IELTS prep plan and a couple of Australian IT programmes to aim at?",
                        "Reyansh is early-funnel and set on Australia but blocked entirely by a not-yet-taken IELTS, which keeps him from shortlisting (reads as DISENGAGEMENT). The single highest-value move is an IELTS prep plan tied to 2–3 concrete targets, so the test becomes progress rather than a wall.",
                        62),
                brief(
                        "Top-of-funnel Australia IT aspirant (set on Australia) blocked by the English test — IELTS not taken, so he hasn't started shortlisting.",
                        "Reyansh wants an Australian IT degree and PR but hasn't taken the IELTS, and that's keeping him from progressing. He's early-stage and a bit hesitant — the test is the unlock.",
                        List.of("Master's in IT in Australia", "PR pathway in Australia", "Get the IELTS done to start applying"),
                        List.of("Hasn't taken the IELTS yet", "Not sure where to begin", "Early-stage, low momentum"),
                        "Make the test the unlock: \"The IELTS is the one thing in the way — let's get a prep plan going and pick a couple of targets.\"",
                        List.of("Pressuring him to shortlist before the test (the test is the blocker)", "Heavy detail — keep it simple while he's early"),
                        List.of("A structured IELTS prep plan (Leap IELTS course)", "2–3 Australian IT target programmes to aim at", "Reassure that prep + targets is the right first step"),
                        "Share an IELTS prep plan and a couple of Australian IT targets.",
                        List.of("Still preparing for IELTS — should I look at colleges yet?")),
                List.of(
                        u("I haven't taken IELTS yet and I'm not sure where to start with colleges in Australia."),
                        a("No problem — the IELTS is usually the first unlock. If you start a prep plan and pick a couple of target IT programmes, your prep gets a lot more focused. Want me to set both up?"),
                        u("Yeah, getting the IELTS sorted first makes sense.")));
    }

    // 14 — Unrealistic expectations → LOW gap (top unis + low budget + backlogs) → alternatives. [Scenario: Unrealistic expectations]
    private static Archetype unrealisticExpectations() {
        return new Archetype("unrealistic_expectations", "Anaya Verma", "anaya.student@sdi.demo",
                "UK", "Business Analytics", "MASTERS", 18,
                Stage.SHORTLISTING, LeadQuality.WARM,
                3, 4, 0, 0, 0, false, true, false, 7, 2, 2,
                new ScriptedSignals(false, HI, MED, N, MED, LO, LO, "UK", "Business Analytics",
                        58, 50, 64,
                        "Set on top-ranked UK universities for business analytics, but a tight budget and several backlogs make the current shortlist unrealistic; needs a candid reality check and alternatives."),
                // Budget 18 LPA vs Oxford/Cambridge ~40 LPA + 4 backlogs + IELTS not taken → penalty ≥3 → LOW gap.
                // dream is a top-10 school; flexibility null (she's fixated) so alternatives fire from the LOW gap.
                new StudentProfile(2024, "B.Com", "6.5 CGPA", 4, 0, 18,
                        "UK", "Business Analytics", "Fall 2026", "Business / data analyst at a global firm",
                        "Dreams of a brand-name UK university", "NONE", null, null, "University of Oxford"),
                reasoning(
                        "Her expectations are unrealistic for now: an 18 LPA budget against ~38–41 LPA top-UK tuition, four backlogs above the norm for those schools, and no IELTS yet — three gaps stacked together.",
                        List.of("Be candid but encouraging: the dream isn't wrong, the current list is a mismatch.",
                                "Lay out the three gaps plainly — budget, backlogs, and the missing IELTS.",
                                "Offer realistic alternatives that still deliver strong analytics outcomes within budget.",
                                "Frame a path: improve IELTS, target attainable schools, revisit reach schools later."),
                        "A candid counsellor call that re-grounds expectations and presents budget-and-admit-realistic alternatives.",
                        "Hi Anaya, love the ambition — let's make it actually work. The top names are a stretch on budget and backlogs right now, but I've got strong analytics options you can get into and afford. Quick call to walk through them?",
                        "Anaya's shortlist (top-ranked UK) is unrealistic against her 18 LPA budget and four backlogs, with no IELTS yet, so the gap is LOW and alternatives are essential. The job is an honest, supportive reset toward attainable, affordable analytics programmes without crushing the ambition.",
                        76),
                brief(
                        "Ambitious UK business-analytics applicant fixed on top-10 names but with an 18 LPA budget, 4 backlogs and no IELTS — expectations are currently unrealistic; needs alternatives.",
                        "Anaya is set on brand-name UK universities for business analytics, but her budget is far below their tuition, she has several backlogs, and she hasn't taken the IELTS. The ambition is fine; the current shortlist is a mismatch.",
                        List.of("Master's in Business Analytics in the UK", "Become a business/data analyst at a global firm", "Get into a strong (ideally brand-name) university"),
                        List.of("Budget far below top-university tuition", "Several backlogs vs competitive norms", "No IELTS taken yet", "Fixation on reach schools"),
                        "Be honest and supportive: \"Your goal is great — let's get you into strong analytics programmes you can actually get into and afford.\"",
                        List.of("Crushing the ambition outright (reframe, don't dismiss)", "Pretending the top names are realistic right now"),
                        List.of("The three gaps: budget, backlogs, IELTS", "Realistic, affordable analytics alternatives", "A path to revisit reach schools after improving IELTS/profile"),
                        "Run a candid reset call and present budget-and-admit-realistic alternatives.",
                        List.of("Can I get into a top-ranked UK university?")),
                List.of(
                        u("I really want to get into a top-ranked UK university for business analytics."),
                        a("Those are excellent goals. With your current budget and academic profile, the very top names are a stretch, but there are strong analytics programmes you can both get into and afford — a counsellor can map realistic options with you."),
                        u("Okay, I'd like to see options I actually have a shot at.")));
    }

    // 15 — Committed, fast mover → HOT, NONE, Counsellor + Call. [Scenario: Application ready]
    private static Archetype committedFastMover() {
        return new Archetype("committed_fast_mover", "Vihaan Bose", "vihaan.student@sdi.demo",
                "Canada", "Computer Science", "MASTERS", 48,
                Stage.APPLICATION, LeadQuality.HOT,
                5, 8, 0, 3, 1, true, true, true, 10, 3, 3,
                new ScriptedSignals(false, N, LO, LO, LO, N, N, "Canada", "Computer Science",
                        90, 92, 90,
                        "Highly committed CS applicant for Canada moving fast; documents in, just needs to submit and close."),
                // Strong, well-resourced applicant; englishTest satisfied (IELTS 7.5). motivation null.
                new StudentProfile(2024, "B.Tech Computer Science", "8.9 CGPA", 0, 0, 48,
                        "Canada", "Computer Science", "Fall 2026", "Software Engineer in Big Tech",
                        null, "IELTS", "7.5", "Set on Canada", "University of Toronto"),
                reasoning(
                        "There is no blocker — shortlist locked, fee paid, documents uploaded, IELTS satisfied; he's simply ready to submit and wants a final confirmation.",
                        List.of("Confirm everything is in place: shortlist, fee, documents, IELTS 7.5.",
                                "Encourage him to submit today while everything is current.",
                                "Offer one final SOP/application review for peace of mind.",
                                "Set up offer tracking so the next phase is ready."),
                        "Confirm completeness on the call and get him to submit today, then switch to offer tracking.",
                        "Hi Vihaan, you're fully ready — shortlist, fee, docs and IELTS all done. Let's do a final review and hit submit today. I'll then set up offer tracking. Quick call now?",
                        "Vihaan is the cleanest HOT case: every funnel signal is positive and his expectations are realistic, so there's no blocker — only the final submit. A quick confirmation-and-submit call, then offer tracking, closes him out.",
                        80),
                brief(
                        "Fully application-ready Canada CS applicant (8.9 CGPA, IELTS 7.5, 48 LPA) — shortlist, fee and documents all done; just needs to submit and move to offer tracking.",
                        "Vihaan is highly committed and moving fast: shortlist locked, fee paid, documents uploaded, IELTS satisfied. He's ready to submit and just wants a final check.",
                        List.of("Master's in Computer Science in Canada", "Become a software engineer in Big Tech", "Submit today and start tracking offers"),
                        List.of("Wants to confirm nothing is missing before submitting"),
                        "Close it: \"You're fully ready — let's do a final review and submit today.\"",
                        List.of("Re-listing steps he's already completed", "Any 'are you sure' hesitation — he's ready"),
                        List.of("Final completeness check (shortlist, fee, docs, IELTS)", "Submit today", "Set up offer tracking for the next phase"),
                        "Do a final review, submit today, then switch to offer tracking.",
                        List.of("Confirming I have everything before I submit?")),
                List.of(
                        u("I'm ready to submit my applications — just confirming I have everything."),
                        a("You're in excellent shape: shortlist locked, fees paid, documents uploaded. Submit now and we'll track the offers — anything specific you want double-checked first?"),
                        u("No, I'll submit today.")));
    }
}
