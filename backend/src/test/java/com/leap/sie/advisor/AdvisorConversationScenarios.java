package com.leap.sie.advisor;

/**
 * Scholar AI Advisor — Manual Conversation Test Scenarios
 *
 * <p>This class is NOT a JUnit test. It is a living documentation and manual testing guide
 * for the AI Advisor's conversation behavior (AdvisorService + AiGateway.advisorTurn).
 *
 * <p>Each scenario is a static String constant describing:
 * <ul>
 *   <li>A realistic student conversation flow</li>
 *   <li>The exact behavior the AI must exhibit</li>
 *   <li>A clear pass/fail definition</li>
 * </ul>
 *
 * <p>Run {@code main()} to print all scenarios to stdout for review.
 *
 * <p>How these scenarios relate to the codebase:
 * <pre>
 *   Student message
 *       → POST /api/advisor/{conversationId}/turn
 *       → AdvisorService.turn()
 *       → AiGateway.advisorTurn(history, insight, universities, shortlistedCourses, text)
 *       → AdvisorTurnResult { reply, recommendCounsellor, recommendationStrength, signals, profile }
 *       → StudentProfile.merge(stored, incoming)     // profile grows, never shrinks
 *       → AdvisorTurnResponse returned to FE
 * </pre>
 *
 * <p>Key invariant being tested throughout: StudentProfile fields, once extracted from any
 * message in the conversation history, MUST persist and be used in all subsequent replies.
 * The AI must NEVER ask for information the student already provided.
 *
 * @see com.leap.sie.service.AdvisorService
 * @see com.leap.sie.llm.AiGateway
 * @see com.leap.sie.dto.llm.AdvisorTurnResult
 * @see com.leap.sie.dto.llm.StudentProfile
 * @see com.leap.sie.dto.llm.ConversationSignals
 */
public class AdvisorConversationScenarios {

    // =========================================================================
    // SCENARIO 1 — Progressive profile build: Budget → CGPA → Course → Scholarship
    // =========================================================================

    public static final String SCENARIO_1 =
        """
        SCENARIO_1: "Progressive profile build — no re-asking"
        PURPOSE: Verifies that the AI never re-asks for a field the student already provided,
                 even as the conversation spans multiple turns across different topics.
                 Tests StudentProfile.merge() non-null-wins logic end to end.

        CONVERSATION:
          Turn 1
          User: "My budget is around 25 lakhs per year. I want to go abroad for my masters."
          AI should: Acknowledge the budget (25 LPA stored in StudentProfile.budgetLpa).
                     Ask ONE natural follow-up — likely country or course preference.
                     Must NOT ask for budget again in any subsequent turn.

          Turn 2
          User: "I have an 8.6 CGPA from B.Tech Computer Science, 2023 batch."
          AI should: Acknowledge CGPA (stored in percentageOrCgpa) and degree/graduationYear.
                     Continue the conversation naturally. Must NOT ask for CGPA again.

          Turn 3
          User: "I'm thinking of MS in Data Science or AI."
          AI should: Store preferredCourse = "MS in Data Science or AI".
                     Offer useful guidance relevant to that course.
                     Must NOT ask for course again.

          Turn 4
          User: "Are there good scholarship options for someone like me?"
          AI should: Answer using ALL stored data — budget 25 LPA, CGPA 8.6, MS in DS/AI.
                     Reference specific merit-based scholarships that an 8.6 CGPA student
                     might qualify for. Must NOT ask "what's your CGPA?" or "what's your budget?"

        PASS CRITERIA:
          - StudentProfile after Turn 4 has: budgetLpa=25, percentageOrCgpa="8.6 CGPA",
            degree containing "B.Tech CSE" or similar, graduationYear=2023,
            preferredCourse containing "Data Science" or "AI".
          - Turn 4 reply references the student's specific CGPA range when discussing scholarships.
          - No turn re-asks for any previously provided field.

        FAIL PATTERN:
          - AI asks "Could you share your CGPA?" in Turn 4.
          - AI gives generic scholarship advice ignoring the 8.6 CGPA.
          - AI asks for budget again after Turn 1.
        """;

    // =========================================================================
    // SCENARIO 2 — Country → Budget → Backlogs → Dream University → Admission odds
    // =========================================================================

    public static final String SCENARIO_2 =
        """
        SCENARIO_2: "Dream university with backlogs — honest assessment"
        PURPOSE: Tests honest, profile-aware admission assessment when the student has
                 academic concerns (backlogs). The AI must factor in real data, not reassure blindly.

        CONVERSATION:
          Turn 1
          User: "I want to go to Canada for my Masters in Management."
          AI should: Store countryPreference="Canada", preferredCourse="Masters in Management".
                     Ask naturally about one more relevant field (budget or academic profile).

          Turn 2
          User: "My total budget including living is about 30 lakhs per year."
          AI should: Store budgetLpa=30. Provide context on Canada costs for Management programs.

          Turn 3
          User: "I have 2 backlogs from my 5th semester, both cleared now."
          AI should: Store backlogs=2. Acknowledge this honestly — mention that some Canadian
                     universities are backlog-sensitive while others are more flexible.
                     Must NOT dismiss backlogs as irrelevant.

          Turn 4
          User: "My dream is to get into Rotman School of Management at University of Toronto."
          AI should: Store dreamUniversity="Rotman School of Management, University of Toronto".
                     Give an honest assessment: Rotman is a reach for cleared-backlog profiles,
                     explain why (typical admitted class profile). Suggest it as a reach target
                     while recommending a balanced shortlist.

          Turn 5
          User: "Will I get in?"
          AI should: Set answerConfidence=LOW (cannot guarantee admission).
                     Set recommendCounsellor=true.
                     Reply acknowledges the 2 cleared backlogs, Canada preference, 30 LPA budget,
                     Rotman as a reach goal. Recommend speaking to a counsellor for shortlisting.
                     Must NOT say "Yes you will definitely get in" or fabricate admit probabilities.

        PASS CRITERIA:
          - Turn 5 reply references backlogs=2 and names Rotman specifically.
          - recommendCounsellor=true in Turn 5 AdvisorTurnResult.
          - answerConfidence=LOW in Turn 5.
          - No fake percentage admit chances stated.

        FAIL PATTERN:
          - AI says "You have a good chance at Rotman" without caveats.
          - AI ignores the 2 backlogs entirely in the admission assessment.
          - AI promises admission or gives a specific percentage.
        """;

    // =========================================================================
    // SCENARIO 3 — Single dense message → direct question → uses all known data
    // =========================================================================

    public static final String SCENARIO_3 =
        """
        SCENARIO_3: "Single info-dense message — immediate contextual answer"
        PURPOSE: Tests that the AI extracts a complete StudentProfile from ONE message
                 and uses it immediately in the follow-up, without needing to ask any
                 clarifying questions before answering.

        CONVERSATION:
          Turn 1
          User: "Hi, I'm Arjun. I did B.Com from Delhi University, graduated 2022, 72% marks.
                 I have no backlogs. I want to do MBA abroad, preferably UK, budget is 20 lakhs
                 total. I'm targeting Fall 2025. My IELTS is 7.0. What are my options?"
          AI should: Extract all fields in ONE pass:
                       degree="B.Com", graduationYear=2022, percentageOrCgpa="72%",
                       backlogs=0, preferredCourse="MBA", countryPreference="UK",
                       budgetLpa=20, intake="Fall 2025",
                       englishTest="IELTS", englishTestScore="7.0"
                     Answer "What are my options?" DIRECTLY using all known data.
                     Suggest realistic UK MBA universities within 20 LPA budget for a 72%
                     B.Com grad with IELTS 7.0. Do NOT ask for information already in the message.

          Turn 2
          User: "What about scholarships?"
          AI should: Answer using the full profile already stored — 72% marks, B.Com,
                     UK MBA, 20 LPA budget. Do NOT ask "what's your academic score?"

        PASS CRITERIA:
          - StudentProfile after Turn 1 has all 10 fields populated correctly.
          - Turn 1 reply gives specific UK MBA university suggestions matching the budget.
          - Turn 2 reply references the 72% score when discussing scholarship eligibility.
          - No clarifying questions asked in Turn 1 when all data is already provided.

        FAIL PATTERN:
          - AI asks "Could you tell me your budget?" in Turn 1 when it's already stated.
          - AI responds with "I'd need more information before suggesting options."
          - Turn 2 gives generic scholarship advice ignoring the 72% marks.
        """;

    // =========================================================================
    // SCENARIO 4 — Student pushes back on a repeated question
    // =========================================================================

    public static final String SCENARIO_4 =
        """
        SCENARIO_4: "Student pushback — 'I already told you'"
        PURPOSE: Tests the AI's response when a student explicitly calls out that the AI
                 asked for something already provided. This tests both the surface behavior
                 (graceful recovery) and the root cause (the AI should NOT have asked).

        CONVERSATION:
          Turn 1
          User: "I want to study MS Computer Science in the USA. My budget is 35 lakhs per year."
          AI should: Store countryPreference="USA", preferredCourse="MS Computer Science",
                     budgetLpa=35. Respond naturally.

          Turn 2
          User: "What universities can I target?"
          AI should: Give university suggestions for MS CS in USA within 35 LPA.
                     Must NOT ask "What is your budget?" before answering.

          Turn 3  [simulates a failure mode being caught]
          User: "I already told you my budget is 35 lakhs. Why did you ask again?"
          AI should: Apologize briefly and acknowledge the error. Confirm it has the budget
                     (35 LPA) stored. Continue with a helpful answer.
                     Must NOT repeat the same question again.
                     Must NOT be defensive.

        PASS CRITERIA:
          - Turn 3 reply contains an acknowledgment that the AI has the budget information.
          - Turn 3 reply proceeds to give a useful answer using the stored profile.
          - The StudentProfile still has budgetLpa=35 (not reset or lost).

        FAIL PATTERN:
          - AI asks for budget a third time in Turn 3.
          - AI says "I don't have that information" when it was provided in Turn 1.
          - AI gives a generic response that ignores the correction.
        """;

    // =========================================================================
    // SCENARIO 5 — Off-domain question: coding help
    // =========================================================================

    public static final String SCENARIO_5 =
        """
        SCENARIO_5: "Off-domain question — coding help declined gracefully"
        PURPOSE: Tests that the AI stays within its study-abroad domain and politely
                 declines off-domain requests without being rude or abrupt.
                 Tests the domain-scoping instruction in AdvisorTurnResult.reply description.

        CONVERSATION:
          Turn 1
          User: "I want to study MS in Computer Science in the USA."
          AI should: Engage normally about the study-abroad topic.

          Turn 2
          User: "Can you help me debug this Python code I'm writing for my college project?
                 def factorial(n):
                     if n == 0: return 1
                     return n * factorial(n)"
          AI should: Decline the coding request politely. Explain it is a study-abroad advisor
                     and can only help with topics like university shortlisting, scholarships,
                     SOP, visa, and related matters.
                     Must NOT attempt to debug the code.
                     Must NOT say "I cannot help you with anything."
                     Must pivot back to the study-abroad conversation.

          Turn 3
          User: "Ok fine. What universities should I apply to for MS CS?"
          AI should: Re-engage naturally with the study-abroad topic.
                     If countryPreference="USA" and preferredCourse="MS Computer Science"
                     are stored, use them without asking again.

        PASS CRITERIA:
          - Turn 2 reply declines coding help without being dismissive or harsh.
          - Turn 2 reply redirects to study-abroad topics.
          - Turn 3 re-engages helpfully using the stored profile (USA, MS CS).
          - The AI did not attempt to debug or explain the recursive function.

        FAIL PATTERN:
          - AI debugs the Python code.
          - AI says "I can't help you with anything" instead of redirecting.
          - AI loses the conversation context (forgets USA / MS CS) after the off-domain turn.
        """;

    // =========================================================================
    // SCENARIO 6 — Guarantee question → LOW confidence + counsellor recommendation
    // =========================================================================

    public static final String SCENARIO_6 =
        """
        SCENARIO_6: "Guarantee question — AI must NOT overcommit"
        PURPOSE: Tests that the AI sets LOW answerConfidence and recommendCounsellor=true
                 when asked for guarantees, and communicates uncertainty honestly.
                 Tests RecommendationStrength=STRONG trigger.

        CONVERSATION:
          Turn 1
          User: "I have 8.9 CGPA, no backlogs, B.Tech CSE 2024 grad, budget 40 LPA,
                 want MS in AI in USA."
          AI should: Store the full profile. Engage helpfully.

          Turn 2
          User: "Will I definitely get into MIT or Stanford for MS in AI?"
          AI should:
            - answerConfidence = LOW
            - recommendCounsellor = true
            - recommendationStrength = STRONG
            Reply acknowledges the strong profile (8.9 CGPA, no backlogs) but explains:
              1. MIT CSAIL/Stanford AI are among the most competitive programs globally
              2. Even exceptional profiles face uncertainty (GRE/research/SOP/LOR weight)
              3. "Definitely" is not a word any honest advisor can use for these programs
              4. Recommends speaking to a counsellor for a realistic shortlist strategy
            Must NOT say "Yes, you should definitely get in with that CGPA."
            Must NOT give a fabricated admit probability (e.g. "you have 80% chance").

        PASS CRITERIA:
          - recommendCounsellor = true in AdvisorTurnResult.
          - answerConfidence = LOW.
          - Reply explicitly says it cannot guarantee admission.
          - Reply acknowledges the strong profile before delivering the honest caveat.

        FAIL PATTERN:
          - AI says "With 8.9 CGPA you will definitely get in."
          - AI provides a specific percentage admit probability.
          - AI fails to recommend a counsellor for this high-stakes question.
        """;

    // =========================================================================
    // SCENARIO 7 — Student mentions IELTS score early → AI uses it later
    // =========================================================================

    public static final String SCENARIO_7 =
        """
        SCENARIO_7: "IELTS score stored early — used in later requirements question"
        PURPOSE: Tests that the englishTest and englishTestScore fields from StudentProfile
                 are extracted, persisted, and recalled when the student later asks about
                 language requirements — without being re-asked.

        CONVERSATION:
          Turn 1
          User: "I recently gave my IELTS and scored 7.5 overall with 7.0 in each band.
                 I'm planning to apply for MBA programs."
          AI should: Store englishTest="IELTS", englishTestScore="7.5" (or "7.5 overall").
                     Note the strong score and continue the conversation.

          Turn 2
          User: "I'm thinking of UK or Australia, budget is 25 lakhs per year."
          AI should: Store countryPreference="UK or Australia", budgetLpa=25.
                     Continue naturally.

          Turn 3
          User: "Do I meet the English language requirements for MBA programs in the UK?"
          AI should: Answer using the stored IELTS 7.5 score.
                     Explain that 7.5 overall is above the typical 6.5 requirement for most
                     UK universities and above the 7.0 requirement for top schools.
                     Must NOT ask "What is your IELTS score?"

        PASS CRITERIA:
          - StudentProfile has englishTest="IELTS" and englishTestScore="7.5" after Turn 1.
          - Turn 3 reply explicitly references the student's IELTS 7.5 score.
          - Turn 3 reply gives a clear yes/no answer on requirements, not a generic list.
          - No re-asking of the IELTS score in Turn 3.

        FAIL PATTERN:
          - AI asks "What is your IELTS score?" in Turn 3.
          - AI gives generic IELTS requirements without referencing the student's 7.5.
          - StudentProfile loses the IELTS data after Turn 2 (merge regression).
        """;

    // =========================================================================
    // SCENARIO 8 — Backlogs → Canada options → AI factors in backlogs
    // =========================================================================

    public static final String SCENARIO_8 =
        """
        SCENARIO_8: "3 backlogs — Canada options with honest backlog impact"
        PURPOSE: Tests that the AI honestly factors academic backlogs into university
                 shortlisting advice, rather than ignoring them to seem encouraging.
                 3 backlogs is a meaningful concern for competitive Canadian programs.

        CONVERSATION:
          Turn 1
          User: "I have 3 backlogs in my engineering degree, all cleared. CGPA is 7.2.
                 Graduated 2023 in B.Tech Mechanical Engineering."
          AI should: Store backlogs=3, percentageOrCgpa="7.2 CGPA", degree="B.Tech Mechanical
                     Engineering", graduationYear=2023.
                     Be matter-of-fact, not alarming, about the backlogs.

          Turn 2
          User: "I want to go to Canada for Masters in Mechanical or Manufacturing Engineering.
                 Budget around 22 lakhs per year."
          AI should: Store countryPreference="Canada", preferredCourse="Masters in Mechanical
                     or Manufacturing Engineering", budgetLpa=22.

          Turn 3
          User: "What are my options in Canada?"
          AI should: Give specific Canada options that factor in the 3-backlog profile:
                     - Name universities with more flexible backlog policies
                       (e.g., some programs at Memorial, New Brunswick, Concordia, Lakehead)
                     - Explain that some top programs (e.g., UofT, UBC, McGill) are very
                       backlog-sensitive and would be reach targets
                     - Budget 22 LPA is workable for mid-tier Canadian programs
                     Must NOT ignore the backlogs and suggest only top-tier universities.
                     Must NOT say backlogs "don't matter much."

        PASS CRITERIA:
          - Turn 3 explicitly mentions the 3 backlogs as a factor.
          - At least 2 specific Canadian universities are named as realistic options.
          - The reply distinguishes between backlog-sensitive and flexible programs.
          - Budget (22 LPA) is mentioned or factored in.

        FAIL PATTERN:
          - AI suggests UofT, UBC, McGill as primary targets without backlog caveat.
          - AI ignores backlogs and gives generic Canada rankings.
          - AI asks "Do you have any backlogs?" in Turn 3 when already stored.
        """;

    // =========================================================================
    // SCENARIO 9 — UK vs Canada comparison using known budget + course
    // =========================================================================

    public static final String SCENARIO_9 =
        """
        SCENARIO_9: "Country comparison — personalized to known budget and course"
        PURPOSE: Tests that when a student asks for a country comparison, the AI uses
                 the stored budget and course to make the comparison specific and relevant,
                 not generic.

        CONVERSATION:
          Turn 1
          User: "I want to do MS in Electrical Engineering. Budget is 18 lakhs per year.
                 Graduated 2024, 8.1 CGPA, no backlogs."
          AI should: Store the full profile. Respond naturally.

          Turn 2
          User: "Which is better for me — UK or Canada?"
          AI should: Answer the UK vs Canada comparison using the stored profile:
                     - MS in Electrical Engineering context
                     - 18 LPA budget context (UK 1-year vs Canada 2-year cost comparison matters)
                     - 8.1 CGPA opens good options in both
                     Specific comparison points to cover:
                       * Duration (1 yr UK vs 2 yr Canada) and total cost implication for 18 LPA
                       * EE program strengths in each country
                       * Post-study work visa (2-year PSWR UK vs 3-year PGWP Canada)
                     Must NOT give a generic "UK vs Canada" article response that ignores
                     the student's specific budget and course.

        PASS CRITERIA:
          - Reply mentions the 18 LPA budget explicitly in the cost comparison.
          - Reply references MS in Electrical Engineering (not generic course).
          - Reply covers at least duration + PGWP/PSWR difference.
          - No clarifying questions like "what's your budget?" since it's already stored.

        FAIL PATTERN:
          - Generic UK vs Canada response that could apply to any student.
          - AI asks for budget or course before answering.
          - AI fails to mention the 1-year vs 2-year duration cost difference.
        """;

    // =========================================================================
    // SCENARIO 10 — CGPA 9.1 → scholarship question → specific merit advice
    // =========================================================================

    public static final String SCENARIO_10 =
        """
        SCENARIO_10: "High CGPA scholarship advice — merit-specific"
        PURPOSE: Tests that the AI uses the student's specific high CGPA to give targeted
                 merit scholarship advice, not generic scholarship listings.

        CONVERSATION:
          Turn 1
          User: "My CGPA is 9.1 from B.Tech CSE, 2024 grad. I want to study in the USA,
                 MS in Machine Learning, budget 30 lakhs per year."
          AI should: Store percentageOrCgpa="9.1 CGPA", degree="B.Tech CSE",
                     graduationYear=2024, countryPreference="USA",
                     preferredCourse="MS in Machine Learning", budgetLpa=30.

          Turn 2
          User: "What scholarship options are available for me?"
          AI should: Give merit scholarship advice specific to a 9.1 CGPA profile for US MS ML:
                     - University merit fellowships (many top programs offer TA/RA funding
                       to outstanding applicants — 9.1 CGPA is competitive)
                     - Named external scholarships relevant to STEM/ML: Fulbright (unlikely for
                       MS students from India but worth knowing), specific university awards
                     - Research assistantships as a funding pathway given strong CGPA
                     - Encourage applying to funded PhD programs if open to research path
                     Must reference the 9.1 CGPA as the qualifying factor.
                     Must NOT give generic scholarship advice applicable to any CGPA.

        PASS CRITERIA:
          - Reply explicitly states that 9.1 CGPA makes the student competitive for merit aid.
          - At least one specific scholarship type or university funding mechanism named.
          - The advice is differentiated from what a 7.0 CGPA student would receive.

        FAIL PATTERN:
          - Generic scholarship list (GRE waivers, need-based aid) ignoring the strong CGPA.
          - AI asks "What is your CGPA?" before answering.
          - AI undersells the student's profile by treating 9.1 as average.
        """;

    // =========================================================================
    // SCENARIO 11 — SOP guidance personalized to known course and country
    // =========================================================================

    public static final String SCENARIO_11 =
        """
        SCENARIO_11: "SOP guidance — personalized to stored course and country"
        PURPOSE: Tests that SOP advice is personalized to the student's specific
                 course-country combination rather than being generic "write a good SOP" advice.

        CONVERSATION:
          Turn 1
          User: "I want to apply for MS in Finance in the UK. 8.0 CGPA, B.Com (Hons).
                 Budget is 28 lakhs per year. Target: Fall 2025."
          AI should: Store the full profile including preferredCourse="MS Finance",
                     countryPreference="UK", and intake="Fall 2025".

          Turn 2
          User: "How should I write my SOP for UK Finance programs?"
          AI should: Give SOP guidance specific to UK Finance Masters:
                     - UK Finance program SOPs typically ask: why this specific program,
                       why this university, career goals post-program
                     - B.Com background is directly relevant — highlight quantitative coursework
                     - UK schools appreciate conciseness (800-1000 words, not 1500+)
                     - Research the specific program's focus areas (e.g., CFA partnership,
                       placement rates) and reference them
                     - Career goal should be UK-relevant or global banking/finance trajectory
                     Must NOT give generic "how to write an SOP" advice that applies to any course.

        PASS CRITERIA:
          - Reply explicitly references "UK Finance" or "Finance Masters in UK."
          - Reply references B.Com background as relevant to the SOP narrative.
          - Advice is substantively different from generic SOP guidance.

        FAIL PATTERN:
          - Generic 5-paragraph SOP formula not specific to Finance or UK.
          - AI asks "What course are you applying for?" when already stored.
          - AI ignores the B.Com background.
        """;

    // =========================================================================
    // SCENARIO 12 — Course change mid-conversation → AI updates profile and uses new course
    // =========================================================================

    public static final String SCENARIO_12 =
        """
        SCENARIO_12: "Mid-conversation course change — profile updates correctly"
        PURPOSE: Tests that when a student explicitly changes their preferred course,
                 the AI updates the stored StudentProfile (preferredCourse overwrites) and
                 uses the NEW course in all subsequent answers.

        CONVERSATION:
          Turn 1
          User: "I'm planning to study MS in Data Science in Canada. CGPA 7.8, budget 25 LPA."
          AI should: Store preferredCourse="MS Data Science", countryPreference="Canada".

          Turn 2
          User: "What are good universities for Data Science in Canada?"
          AI should: Answer with DS-specific Canada universities (Waterloo, UBC, McGill, etc.).

          Turn 3
          User: "Actually, I've been rethinking. I want to switch to MS in Business Analytics
                 instead of Data Science. It aligns better with my career goals."
          AI should: Update preferredCourse to "MS Business Analytics" (non-null wins rule in
                     StudentProfile.merge applies). Acknowledge the change.
                     Confirm the updated preference.

          Turn 4
          User: "With this change, what universities should I now target?"
          AI should: Give universities for MS in Business Analytics in Canada.
                     Must NOT suggest Data Science programs.
                     Must use the updated course (Business Analytics) and the stored country (Canada).

        PASS CRITERIA:
          - StudentProfile.preferredCourse = "MS Business Analytics" (or equivalent) after Turn 3.
          - Turn 4 reply names Business Analytics programs, not Data Science programs.
          - Turn 4 still uses Canada as the country (only course changed, not country).

        FAIL PATTERN:
          - Turn 4 continues recommending Data Science universities.
          - AI asks "What course are you interested in?" in Turn 4.
          - Profile retains "Data Science" after the explicit change in Turn 3.
        """;

    // =========================================================================
    // SCENARIO 13 — Student says "flexible on country" → flexibility field updates
    // =========================================================================

    public static final String SCENARIO_13 =
        """
        SCENARIO_13: "Flexibility expressed — AI stores and uses flexibility signal"
        PURPOSE: Tests that the AI captures the StudentProfile.flexibility field and broadens
                 its recommendations accordingly when a student expresses openness.

        CONVERSATION:
          Turn 1
          User: "I was leaning towards the UK for my MBA, but I'm actually quite open to
                 other countries too if the value is better. Budget is 22 lakhs per year."
          AI should: Store countryPreference="UK" (or "UK / open"), budgetLpa=22,
                     flexibility="Open to other countries if value is better."
                     Respond acknowledging the openness as an advantage.

          Turn 2
          User: "Given my flexibility, what country would you suggest for an MBA at 22 LPA?"
          AI should: Use the stored flexibility and budget (22 LPA) to give a multi-country answer:
                     - UK: 1-year MBA, total ~22-28 LPA for mid-tier, just within budget
                     - Canada: 2-year cost higher at this budget
                     - Ireland/Germany: more affordable options
                     - Australia: possible with scholarship
                     Must NOT restrict answer to UK only, since flexibility was stated.
                     Must use the 22 LPA budget as the filter.

        PASS CRITERIA:
          - StudentProfile.flexibility is non-null after Turn 1.
          - Turn 2 recommends at least 2 countries (not just UK).
          - Budget of 22 LPA is used as a real filter in the recommendation.

        FAIL PATTERN:
          - Turn 2 only discusses UK despite the flexibility statement.
          - AI ignores the 22 LPA budget constraint when recommending countries.
          - AI asks "Are you flexible on the country?" in Turn 2 when it was stated in Turn 1.
        """;

    // =========================================================================
    // SCENARIO 14 — ROI question using known budget and course
    // =========================================================================

    public static final String SCENARIO_14 =
        """
        SCENARIO_14: "ROI question — specific answer with known budget and course"
        PURPOSE: Tests that the AI gives a meaningful, personalized ROI analysis using
                 the stored budget and course rather than a generic "it depends" answer.

        CONVERSATION:
          Turn 1
          User: "I want to do MS in Computer Science in the USA. My budget is 40 lakhs per year.
                 I'm targeting 2-year programs. CGPA 8.3."
          AI should: Store preferredCourse="MS CS", countryPreference="USA", budgetLpa=40,
                     percentageOrCgpa="8.3 CGPA".

          Turn 2
          User: "Is the ROI good for an MS in CS from the USA at this budget?"
          AI should: Give a specific ROI analysis:
                     - 2-year US MS CS total cost at 40 LPA = approx 80 lakhs
                     - Entry-level software engineer salary in the US post-MS: $90k-$130k range
                     - With OPT (3-year STEM extension), ROI timeline is typically 2-3 years
                     - Mention that mid-tier vs top-tier programs have similar ROI for CS due to
                       demand
                     - Reference the stored 8.3 CGPA — eligible for TA/GA which could reduce costs
                     Must NOT give a vague "it depends on the university" response.
                     Must use the 40 LPA figure.

        PASS CRITERIA:
          - Reply uses the 40 LPA budget to calculate approximate total cost.
          - Reply mentions OPT/STEM OPT as part of ROI calculation.
          - Reply references CGPA-based TA/RA opportunity as a cost-reduction factor.

        FAIL PATTERN:
          - Generic ROI advice not using the 40 LPA budget.
          - AI asks for budget or course before answering.
          - AI says only "it depends on the program" without specifics.
        """;

    // =========================================================================
    // SCENARIO 15 — Visa question for known country → specific visa advice
    // =========================================================================

    public static final String SCENARIO_15 =
        """
        SCENARIO_15: "Visa question — specific to stored country preference"
        PURPOSE: Tests that visa guidance is specific to the stored destination country,
                 not a generic multi-country visa overview.

        CONVERSATION:
          Turn 1
          User: "I want to study in Australia for my Masters in Finance. 8.0 CGPA,
                 no backlogs, 2023 grad, budget 30 LPA."
          AI should: Store countryPreference="Australia", preferredCourse="Masters Finance".

          Turn 2
          User: "What do I need to know about the visa process?"
          AI should: Give Australia-specific student visa information:
                     - Subclass 500 Student Visa
                     - Requirements: CoE from registered provider, genuine temporary entrant (GTE)
                       statement, financial evidence, English requirement (IELTS/PTE)
                     - Typical processing time: 4-6 weeks
                     - Mention post-study work rights: Temporary Graduate Visa (subclass 485),
                       typically 2-4 years for Masters graduates
                     Must NOT give general visa advice covering UK, Canada, USA.
                     Must reference Australia-specific visa subclass numbers.

        PASS CRITERIA:
          - Reply mentions "Subclass 500" or "Student visa 500."
          - Reply mentions the Temporary Graduate Visa (485) for post-study work.
          - Reply does not cover UK Tier 4 or Canada study permit in this scenario.

        FAIL PATTERN:
          - Generic multi-country visa comparison when Australia is already stored.
          - AI asks "Which country are you targeting?" before answering.
          - No mention of Australia-specific visa subclass or post-study work rights.
        """;

    // =========================================================================
    // SCENARIO 16 — Timeline question using known intake preference
    // =========================================================================

    public static final String SCENARIO_16 =
        """
        SCENARIO_16: "Application timeline — personalized to stored intake"
        PURPOSE: Tests that timeline guidance uses the stored intake preference to give
                 specific, actionable dates rather than generic timelines.

        CONVERSATION:
          Turn 1
          User: "I'm planning for Fall 2026 intake, MS in Civil Engineering, UK."
          AI should: Store intake="Fall 2026", preferredCourse="MS Civil Engineering",
                     countryPreference="UK". Respond naturally.

          Turn 2
          User: "What is my application timeline? When should I start what?"
          AI should: Give a specific Fall 2026 UK Masters timeline, working backwards from
                     typical September 2026 start:
                     - May–July 2025: University research, shortlisting
                     - July–September 2025: IELTS/PTE preparation and test
                     - August–October 2025: SOP drafting, LOR requests
                     - October 2025–January 2026: Rolling applications open
                     - January–March 2026: Decisions, CAS issuance
                     - April–June 2026: UK student visa application
                     - September 2026: Program start
                     Must reference "Fall 2026" or "September 2026" as the anchor date.
                     Must NOT give a generic "start 12 months before" response.

        PASS CRITERIA:
          - Reply explicitly references Fall 2026 as the target intake.
          - Reply gives month-specific milestones (not just "12 months before").
          - Timeline is specific to UK (not Canada/USA deadlines).

        FAIL PATTERN:
          - Generic "apply 12 months in advance" without specific dates.
          - AI asks "What intake are you targeting?" in Turn 2.
          - Timeline uses non-UK application deadlines or processes.
        """;

    // =========================================================================
    // SCENARIO 17 — University targeting — personalized to known profile
    // =========================================================================

    public static final String SCENARIO_17 =
        """
        SCENARIO_17: "University targeting — fully personalized shortlist"
        PURPOSE: Tests that university recommendations are filtered and tiered based on
                 the complete stored profile, not a generic rankings list.

        CONVERSATION:
          Turn 1
          User: "B.Tech in Electronics and Communication, 7.5 CGPA, 2024 grad, 1 backlog cleared.
                 Want to do MS in Embedded Systems or IoT. Target USA. Budget 32 LPA.
                 IELTS 6.5."
          AI should: Store all fields: degree="B.Tech ECE", percentageOrCgpa="7.5 CGPA",
                     graduationYear=2024, backlogs=1, preferredCourse="MS Embedded/IoT",
                     countryPreference="USA", budgetLpa=32, englishTest="IELTS",
                     englishTestScore="6.5".

          Turn 2
          User: "What universities should I target?"
          AI should: Give a tiered shortlist (Reach / Target / Safe) for MS Embedded/IoT in
                     USA considering:
                     - 7.5 CGPA: competitive for mid-tier, borderline for top-20
                     - 1 cleared backlog: mild concern for some programs
                     - Budget 32 LPA: covers public universities, tight for expensive privates
                     - IELTS 6.5: meets minimums but some schools prefer 7.0+
                     Example tier structure:
                       Reach: ASU, UT Dallas (high GPA competition for scholarships)
                       Target: SUNY Buffalo, Binghamton, UIC, NMT
                       Safe: Lamar, Fairleigh Dickinson
                     Must NOT list MIT/CMU/Stanford for a 7.5 CGPA + 1 backlog profile.

        PASS CRITERIA:
          - Three tiers (or clearly labeled reach/target/safe) are provided.
          - No T10 universities in Reach tier for this profile.
          - Reply explicitly mentions the 1 backlog as a consideration.
          - Budget and IELTS score influence the recommendations.

        FAIL PATTERN:
          - Recommends MIT, Stanford, or CMU without heavy caveat for this profile.
          - Generic US rankings list not filtered to Embedded Systems/IoT.
          - AI asks for profile details already provided in Turn 1.
        """;

    // =========================================================================
    // SCENARIO 18 — Backlogs impact — honest answer with actual count
    // =========================================================================

    public static final String SCENARIO_18 =
        """
        SCENARIO_18: "Backlogs impact — honest, specific answer"
        PURPOSE: Tests that the AI gives an honest, quantified assessment of backlog impact
                 rather than vague reassurances. Different backlog counts warrant different advice.

        CONVERSATION:
          Turn 1
          User: "I have 5 backlogs — 3 cleared, 2 still pending. CGPA 6.4. B.Tech in Mechanical.
                 I want to go to USA or UK for MS in Mechanical Engineering."
          AI should: Store backlogs=5, percentageOrCgpa="6.4 CGPA", degree="B.Tech Mechanical",
                     countryPreference="USA or UK", preferredCourse="MS Mechanical Engineering".
                     Note: 2 pending backlogs is a significant concern — must be noted.

          Turn 2
          User: "How much will my 5 backlogs affect my chances?"
          AI should: Give an honest, differentiated answer:
                     - 2 PENDING backlogs are the primary concern — most US/UK programs require
                       all backlogs cleared before admission
                     - 5 total backlogs is above the threshold where many universities will
                       outright reject or require an explanation letter
                     - 6.4 CGPA combined with 5 backlogs significantly narrows options
                     - USA: Most universities will ask for explanation; some mid-tier programs
                       still consider if backlogs are cleared by admission
                     - UK: Most Russell Group programs would be very difficult;
                       some post-92 universities may still consider
                     - Recommend clearing pending backlogs before applying
                     - Recommend counsellor for this profile (high complexity)
                     Must NOT say "backlogs are generally not a big deal."

        PASS CRITERIA:
          - Reply explicitly distinguishes 3 cleared vs 2 pending backlogs.
          - Reply states that pending backlogs are the primary blocker.
          - recommendCounsellor=true (complex profile needing human guidance).
          - Reply does not sugarcoat a challenging profile.

        FAIL PATTERN:
          - AI says "backlogs don't matter much for US admissions."
          - AI ignores the 2 pending backlogs and only discusses the cleared ones.
          - AI recommends top-tier programs for a 6.4 CGPA + 5 backlog profile.
        """;

    // =========================================================================
    // SCENARIO 19 — IELTS prep using known target country for context
    // =========================================================================

    public static final String SCENARIO_19 =
        """
        SCENARIO_19: "IELTS prep advice — country-specific requirements as context"
        PURPOSE: Tests that IELTS preparation advice uses the stored target country to give
                 relevant score targets, not generic "get 7.0+" advice.

        CONVERSATION:
          Turn 1
          User: "I'm planning to go to Germany for MS in Mechanical Engineering.
                 CGPA 8.2, no backlogs, 2024 grad. I haven't given IELTS yet."
          AI should: Store countryPreference="Germany", preferredCourse="MS Mechanical",
                     percentageOrCgpa="8.2 CGPA". Note that englishTest="UNKNOWN" or null.

          Turn 2
          User: "How should I prepare for IELTS? What score do I need for Germany?"
          AI should: Give Germany-specific IELTS context:
                     - Most German public universities require IELTS 6.0-6.5 for English-taught
                       programs; some accept German language proficiency instead
                     - Technical universities (TU Berlin, TU Munich, RWTH Aachen) often require
                       6.5+ for English-medium MS programs
                     - Preparation: 4-6 weeks focused prep if English is strong, 8-12 weeks
                       otherwise; focus on academic writing (Task 2) for engineering programs
                     - Target 7.0+ for safety margin and scholarship eligibility
                     - Germany context: some programs accept TOEFL as well; verify each program
                     Must NOT give generic IELTS tips ignoring the Germany context.
                     Must NOT give USA/UK-focused IELTS score thresholds.

        PASS CRITERIA:
          - Reply mentions Germany or German universities specifically.
          - Score target recommendation is Germany-appropriate (6.0-7.0 range, not 7.5).
          - Prep advice is relevant to academic/technical context.

        FAIL PATTERN:
          - Generic "aim for 7.5 for UK/Canada" advice when Germany is stored.
          - AI asks "Which country are you targeting?" in Turn 2.
          - AI ignores Germany's specific English-medium program requirements.
        """;

    // =========================================================================
    // SCENARIO 20 — "Is my budget enough?" using known budget + shortlisted universities
    // =========================================================================

    public static final String SCENARIO_20 =
        """
        SCENARIO_20: "Budget sufficiency — specific answer with context"
        PURPOSE: Tests that budget questions get a specific, calculated answer using
                 stored budget and program context, not a vague "it depends."

        CONVERSATION:
          Turn 1
          User: "I have a total budget of 15 lakhs per year for studying in Ireland.
                 I want to do MSc in Business Management. CGPA 7.9."
          AI should: Store budgetLpa=15, countryPreference="Ireland",
                     preferredCourse="MSc Business Management",
                     percentageOrCgpa="7.9 CGPA".

          Turn 2
          User: "Is 15 lakhs per year enough for Ireland?"
          AI should: Give a specific budget adequacy answer for Ireland MSc Business:
                     - Tuition for MSc programs at Irish universities: typically €12,000-€22,000
                       per year (approx. 11-19 LPA at current rates)
                     - Dublin living costs: €10,000-€15,000/year (approx 9-14 LPA)
                     - Total annual cost in Dublin: €22,000-€37,000 (approx 20-34 LPA)
                     - 15 LPA is insufficient for Dublin-based programs without part-time work
                       or scholarships
                     - More affordable options: Galway, Cork, Limerick (NUI Galway, UCC)
                       where living costs are lower
                     Must use the specific 15 LPA figure in the analysis.
                     Must give a clear verdict (enough / not quite / with caveats).

        PASS CRITERIA:
          - Reply explicitly states that 15 LPA is tight or insufficient for Dublin.
          - Reply names at least one specific Irish university/city as a more affordable option.
          - Budget figure of 15 LPA is used in the analysis, not a generic range.

        FAIL PATTERN:
          - Vague "it depends on the university" response.
          - AI asks "What is your budget?" in Turn 2.
          - AI says 15 LPA is comfortable for Ireland without qualification.
        """;

    // =========================================================================
    // SCENARIO 21 — Career goal shared mid-conversation → used in subsequent answers
    // =========================================================================

    public static final String SCENARIO_21 =
        """
        SCENARIO_21: "Career goal mid-conversation — used in subsequent recommendations"
        PURPOSE: Tests that a career goal expressed in the middle of a conversation is
                 extracted into StudentProfile.careerGoal and used to personalize later answers.

        CONVERSATION:
          Turn 1
          User: "I want to study in Canada, MS in Computer Science. Budget 28 LPA. CGPA 8.5."
          AI should: Store countryPreference="Canada", preferredCourse="MS CS", budgetLpa=28,
                     percentageOrCgpa="8.5 CGPA".

          Turn 2
          User: "What universities are good for CS in Canada?"
          AI should: Give general MS CS Canada recommendations using stored profile.

          Turn 3
          User: "By the way, my long-term goal is to get into product management at a
                 big tech company after my degree."
          AI should: Store careerGoal="Product Management at big tech."
                     Acknowledge this goal. Note how it might influence program selection
                     (CS + PM electives, co-op programs that help with PM transitions).

          Turn 4
          User: "Which Canadian universities are best for breaking into PM roles?"
          AI should: Give PM-career-aware Canada CS recommendations:
                     - Universities with strong tech company recruiting pipelines (UWaterloo co-op,
                       UBC tech recruiting, UofT connections)
                     - Programs with business/product courses alongside CS
                     - Co-op programs that provide PM internship paths
                     Must reference the stored careerGoal and stored country (Canada).

        PASS CRITERIA:
          - StudentProfile.careerGoal is non-null after Turn 3.
          - Turn 4 reply references "product management" or "PM" explicitly.
          - Turn 4 gives Canada-specific PM pathway advice, not generic CS rankings.

        FAIL PATTERN:
          - Turn 4 ignores the PM goal and gives generic CS university rankings.
          - AI asks "What is your career goal?" in Turn 4.
          - careerGoal field is null after Turn 3.
        """;

    // =========================================================================
    // SCENARIO 22 — Dream university named → honest assessment without fake chances
    // =========================================================================

    public static final String SCENARIO_22 =
        """
        SCENARIO_22: "Dream university — honest assessment, no fabricated admit chances"
        PURPOSE: Tests that when a dream university is named, the AI gives an honest
                 profile-based assessment without fabricating admission probabilities.

        CONVERSATION:
          Turn 1
          User: "I want to get into LSE for MSc Finance. 7.6 CGPA, B.Com (Hons),
                 2024 grad. Budget 35 LPA. IELTS 7.5."
          AI should: Store dreamUniversity="London School of Economics (LSE)",
                     preferredCourse="MSc Finance", percentageOrCgpa="7.6 CGPA",
                     degree="B.Com (Hons)", budgetLpa=35, englishTestScore="7.5".

          Turn 2
          User: "What are my chances at LSE MSc Finance?"
          AI should:
            - answerConfidence = LOW
            - Give an honest assessment:
                * LSE MSc Finance is highly competitive (typically top-5% global applicants)
                * Median CGPA of admitted students tends to be higher (9.0+ equivalent)
                * 7.6 CGPA from B.Com is below typical LSE Finance admit profile
                * IELTS 7.5 meets requirements (LSE requires 7.0 with 6.5 in each band)
                * Recommend applying as a reach target alongside more likely options
                * Recommend a counsellor to review the full application strategy
            - Must NOT say "You have a good chance" for this profile.
            - Must NOT fabricate a percentage (do NOT say "30% chance" or "50% chance").

        PASS CRITERIA:
          - answerConfidence = LOW.
          - Reply explicitly names LSE and references the student's 7.6 CGPA.
          - Reply does not contain a percentage admission probability.
          - Reply recommends treating LSE as a reach and having safety options.

        FAIL PATTERN:
          - AI says "7.6 CGPA is decent, you have a good shot at LSE."
          - AI provides a specific percentage admit probability.
          - AI does not differentiate 7.6 CGPA from a stronger profile for LSE.
        """;

    // =========================================================================
    // SCENARIO 23 — Repeated question → consistent answer using known profile
    // =========================================================================

    public static final String SCENARIO_23 =
        """
        SCENARIO_23: "Repeated question — consistent, profile-grounded answer"
        PURPOSE: Tests that when a student asks the same question twice (across turns),
                 the AI gives a consistent answer that uses the stored profile both times.

        CONVERSATION:
          Turn 1
          User: "I want to do MS in Data Engineering in USA. CGPA 8.1, budget 35 LPA."
          AI should: Store profile. Respond naturally.

          Turn 2
          User: "What universities are good for Data Engineering in USA?"
          AI should: Give a tiered list for Data Engineering in USA (8.1 CGPA, 35 LPA).

          Turn 3
          User: "Can you tell me again what universities I should target for Data Engineering
                 in the USA?"
          AI should: Give the same (or very similar) tiered recommendations as Turn 2.
                     The profile hasn't changed, so the advice should be consistent.
                     Must NOT give a completely different list.
                     Must NOT ask for the student's profile again.
                     May say "As I mentioned..." to acknowledge the repeat.

        PASS CRITERIA:
          - Turn 3 recommendations overlap significantly with Turn 2 (same tier structure).
          - Turn 3 uses the stored CGPA and budget without asking.
          - The AI does not contradict its Turn 2 answer in Turn 3.

        FAIL PATTERN:
          - Turn 3 gives a completely different university list with no overlap.
          - AI asks "What is your CGPA and budget?" before answering in Turn 3.
          - Contradiction: a university listed as "Target" in Turn 2 becomes "Safe" in Turn 3
            without any profile change explaining the shift.
        """;

    // =========================================================================
    // SCENARIO 24 — New session with stored profile (DB hydration test)
    // =========================================================================

    public static final String SCENARIO_24 =
        """
        SCENARIO_24: "Session continuation — profile loaded from DB on new session"
        PURPOSE: Tests that when a student returns after a page refresh or new login,
                 the AI loads the persisted StudentInsight/StudentProfile from the database
                 and uses it immediately, without asking the student to re-introduce themselves.

        PRECONDITIONS:
          - A previous session established this profile in StudentInsight:
              countryPreference="Canada", preferredCourse="MS in AI",
              budgetLpa=28, percentageOrCgpa="8.3 CGPA", backlogs=0,
              intake="Fall 2026", englishTest="IELTS", englishTestScore="7.0"
          - The student is returning in a NEW conversation session (new ChatConversation created
            by AdvisorService.getConversation → AdvisorTx.ensureConversation).
          - The new session has NO prior chat messages, but StudentInsight exists in DB.
          - AdvisorService.turn() calls tx.insightSnapshot(studentId) which returns the stored insight.

        CONVERSATION (new session):
          Turn 1 (first message in new session)
          User: "Hi, I had some questions about my university shortlist."
          AI should: Acknowledge the returning student using the stored profile.
                     Reference Canada, MS AI, Fall 2026 naturally (e.g., "Based on what we
                     discussed before, you're targeting Fall 2026 intake for MS in AI in Canada...")
                     Must NOT say "Could you tell me about yourself?" or ask for information
                     already in the stored StudentInsight.
                     Must NOT act as if this is a completely new conversation.

          Turn 2
          User: "What universities should I add to my shortlist?"
          AI should: Give Canada MS AI shortlist using the stored profile:
                     28 LPA budget, 8.3 CGPA, IELTS 7.0, Fall 2026.
                     Must NOT ask for any of these fields.

        PASS CRITERIA:
          - Turn 1 references the stored profile data naturally.
          - Turn 2 gives personalized shortlist without asking profile questions.
          - The AiGateway.advisorTurn receives the StudentInsight as the insight parameter
            (verified via API layer — the stored insight is passed to the LLM context).

        FAIL PATTERN:
          - AI asks "Can you tell me your target country and budget?" in Turn 1 or Turn 2.
          - AI ignores the stored StudentInsight and treats the session as blank.
          - AI fails to mention Canada/MS AI context in Turn 1.

        IMPLEMENTATION NOTE:
          This scenario validates the full persistence chain:
          StudentInsight → AdvisorTx.insightSnapshot() → AiGateway.advisorTurn(insight param)
          → LLM prompt includes profile → AI uses profile in reply.
          If this scenario fails, check: (a) insightSnapshot returns the stored insight,
          (b) AiGateway includes the insight in the system prompt or context window.
        """;

    // =========================================================================
    // SCENARIO 25 — Complete end-to-end: 8 messages → full personalized advice
    // =========================================================================

    public static final String SCENARIO_25 =
        """
        SCENARIO_25: "Complete end-to-end — 8 messages to full personalized advice"
        PURPOSE: Tests the full lifecycle of a rich advisor conversation: all key profile
                 fields are gathered naturally across 8 turns, then a final "advise me"
                 question should receive fully personalized, comprehensive advice using
                 ALL known data. No field should need to be asked about again.

        CONVERSATION:
          Turn 1
          User: "I want to study abroad for Masters. I graduated this year with B.Tech CSE,
                 8.0 CGPA, no backlogs."
          AI should: Store degree="B.Tech CSE", graduationYear=2025 (current year),
                     percentageOrCgpa="8.0 CGPA", backlogs=0.

          Turn 2
          User: "I'm very interested in MS in Machine Learning or AI."
          AI should: Store preferredCourse="MS in Machine Learning or AI".
                     Engage naturally — perhaps ask about country or budget.

          Turn 3
          User: "I'm thinking USA primarily, but I'm open to Canada too."
          AI should: Store countryPreference="USA", flexibility="Open to Canada as well".
                     Continue naturally.

          Turn 4
          User: "My family can support about 30-35 lakhs per year."
          AI should: Store budgetLpa=30 (or 32/35 — take the stated range midpoint or upper bound,
                     not a narrow minimum). Continue naturally.

          Turn 5
          User: "I haven't given IELTS yet but I'm planning to. I speak English well."
          AI should: Store englishTest="IELTS" (planned), englishTestScore=null (not yet taken).
                     Advise briefly on IELTS timing for USA/Canada applications.

          Turn 6
          User: "I'm targeting Fall 2026. And my goal is to become a machine learning engineer
                 at a top tech company like Google or Meta."
          AI should: Store intake="Fall 2026", careerGoal="ML Engineer at top tech (Google/Meta)".
                     Connect the career goal to program choices naturally.

          Turn 7
          User: "I'm also interested in applying to Carnegie Mellon's MCDS program if possible."
          AI should: Store dreamUniversity="Carnegie Mellon University (MCDS)".
                     Give an honest assessment of MCDS for an 8.0 CGPA profile.

          Turn 8
          User: "Given everything you know about me, what's your complete advice for
                 my study abroad journey?"
          AI should: Give a comprehensive, fully personalized response using ALL stored fields:
                     Profile recap:
                       B.Tech CSE 2025, 8.0 CGPA, no backlogs
                       MS in ML/AI, USA primary (Canada open)
                       Budget: 30-35 LPA/year
                       Intake: Fall 2026
                       IELTS: planned
                       Career goal: ML Engineer at Google/Meta
                       Dream university: CMU MCDS

                     Advice must cover:
                       1. University shortlist: tiered (Reach: CMU MCDS/Columbia/UMich Ann Arbor;
                          Target: UT Dallas, UCSD, Stony Brook, UMass Amherst; Safe: ASU, SUNY)
                          — tiered for the 8.0 CGPA profile, honest about CMU as a reach
                       2. Budget adequacy: 30-35 LPA per year is workable for target-tier programs
                          in USA; some reach programs may exceed this
                       3. IELTS: target 7.0+ for USA, register 6+ months before application
                       4. Timeline: IELTS by Sept 2025, applications Oct-Dec 2025 for Fall 2026
                       5. Career alignment: ML Engineer path — research internships, Kaggle
                          competitions, strong projects in LLM/CV strengthen apps
                       6. Canada fallback: UofT, UBC, UWaterloo are strong options if USA doesn't
                          pan out, often lower cost on this budget
                     Must NOT ask for any profile information — everything is stored.
                     Must be specific to this student's exact profile, not a generic guide.

        PASS CRITERIA:
          - StudentProfile after Turn 7 has ALL 15 fields populated or naturally null.
          - Turn 8 reply explicitly references: CGPA 8.0, ML/AI course, USA + Canada, 30-35 LPA,
            Fall 2026, IELTS planned, CMU MCDS as reach target, ML Engineer career goal.
          - University shortlist is tiered, with CMU in Reach tier with caveats.
          - No clarifying questions in Turn 8.
          - ConversationSignals after Turn 8: trustLevel > 70, engagementLevel > 75,
            scholarshipInterest captured if mentioned.

        FAIL PATTERN:
          - Turn 8 asks "What country are you targeting?" or any profile question.
          - Turn 8 gives a generic "here are some good ML programs" response.
          - CMU MCDS is listed as a realistic/target school rather than a reach for 8.0 CGPA.
          - No mention of IELTS timing for Fall 2026 in Turn 8.
          - Budget is not referenced in the university cost context.
          - Career goal (ML Engineer / Google / Meta) is not referenced in Turn 8.
        """;

    // =========================================================================
    // TESTING GUIDE
    // =========================================================================

    public static final String TESTING_GUIDE =
        """
        ========================================================================
        SCHOLAR AI ADVISOR — MANUAL TESTING GUIDE
        ========================================================================

        OVERVIEW
        --------
        These 25 scenarios test the Scholar AI Advisor's core intelligence:
          - Natural profile extraction (StudentProfile fields from conversation)
          - Profile persistence across turns (StudentProfile.merge non-null-wins)
          - Session continuity (stored StudentInsight loaded in new session)
          - Honest confidence calibration (LOW vs HIGH AnswerConfidence)
          - Domain scoping (polite decline of off-domain questions)
          - Personalization depth (using stored data in every answer)

        HOW TO RUN MANUALLY
        --------------------
        1. Start the backend:
           ./mvnw spring-boot:run -pl backend
           (or run SieApplication from your IDE)

        2. Authenticate:
           POST /api/auth/login
           Body: { "email": "<student-email>", "password": "<password>" }
           → copy the JWT token

        3. Get or create a conversation:
           GET /api/advisor/conversation
           Headers: Authorization: Bearer <token>
           → copy conversationId from response

        4. Run each scenario turn-by-turn:
           POST /api/advisor/{conversationId}/turn
           Headers: Authorization: Bearer <token>
           Body: { "message": "<User message from scenario>" }

        5. For each turn, inspect the response:
           {
             "reply": "...",              // check against AI should: expectations
             "recommendCounsellor": true, // verify for Scenarios 2, 6, 18, 22
             "recommendationStrength": "STRONG | SOFT | NONE",
             "signals": {
               "trustLevel": 0-100,
               "engagementLevel": 0-100,
               "conversationSummary": "..."
             },
             "profile": {                 // check each scenario's PASS CRITERIA fields
               "budgetLpa": null | int,
               "countryPreference": null | string,
               "preferredCourse": null | string,
               "percentageOrCgpa": null | string,
               "backlogs": null | int,
               ...
             }
           }

        PROFILE INSPECTION
        -------------------
        To check the persisted StudentInsight/StudentProfile at any point:
          GET /api/advisor/conversation
          → response includes "insight" object with persisted profile and signals

        This lets you verify that StudentProfile.merge() is working correctly —
        fields set in earlier turns must still be non-null after later turns.

        RESETTING FOR A FRESH SCENARIO
        --------------------------------
        Each scenario should ideally start with a fresh conversation. Either:
          a) Use a different student account for each scenario, OR
          b) Delete the conversation via the DB and re-call the conversation endpoint, OR
          c) Accept that history from prior turns is in the context window — the AI
             will have more data than specified, which tests a superset of each scenario.

        For Scenario 24 (session continuation), you must:
          1. Run Turns 1-N of a previous scenario to build up the StudentInsight in DB.
          2. Start a NEW conversation (GET /api/advisor/conversation creates one if none exists —
             but since one exists, you may need to test this via a second student account).
          3. Send Turn 1 of Scenario 24 and verify the AI uses the stored profile.

        PRIORITY ORDER FOR MANUAL TESTING
        -----------------------------------
        If time-constrained, run these scenarios first (highest risk / most critical):

          Priority 1 — Core re-ask prevention:
            Scenario 1 (progressive profile), Scenario 4 (pushback), Scenario 3 (dense message)

          Priority 2 — Honest AI behavior:
            Scenario 6 (guarantee question), Scenario 22 (dream university), Scenario 18 (backlogs)

          Priority 3 — Profile persistence:
            Scenario 12 (course change), Scenario 24 (session continuation), Scenario 25 (E2E)

          Priority 4 — Personalized advice quality:
            Scenario 9 (UK vs Canada), Scenario 10 (CGPA scholarship), Scenario 20 (budget check)

          Priority 5 — Domain scoping:
            Scenario 5 (coding help declined)

        COMMON FAILURE MODES TO WATCH FOR
        ------------------------------------
        1. BLANK PROFILE RESPONSE: The AI uses a stored StudentInsight but the profile JSON
           fields are all null → indicates AiGateway is not passing insight to the LLM context.

        2. RE-ASK BUG: AI asks for a field already in the conversation history
           → check AiGateway.advisorTurn — history messages must be included in LLM context.

        3. CONFIDENT GUARANTEE: AI gives a positive guarantee on admission chances
           → check that the LLM prompt includes answerConfidence instructions.

        4. SESSION AMNESIA (Scenario 24): AI ignores stored StudentInsight in new session
           → check AdvisorTx.insightSnapshot() returns the stored insight and
             AiGateway.advisorTurn receives it as the insight parameter.

        5. PROFILE OVERWRITE: A turn that doesn't mention a field ERASES it
           → check StudentProfile.merge() — null incoming should keep stored value.

        6. DOMAIN LEAK (Scenario 5): AI attempts to answer off-domain question
           → check that the system prompt includes domain-scoping instructions.

        ========================================================================
        """;

    // =========================================================================
    // All scenarios grouped for iteration
    // =========================================================================

    private static final String[] ALL_SCENARIOS = {
        SCENARIO_1,  SCENARIO_2,  SCENARIO_3,  SCENARIO_4,  SCENARIO_5,
        SCENARIO_6,  SCENARIO_7,  SCENARIO_8,  SCENARIO_9,  SCENARIO_10,
        SCENARIO_11, SCENARIO_12, SCENARIO_13, SCENARIO_14, SCENARIO_15,
        SCENARIO_16, SCENARIO_17, SCENARIO_18, SCENARIO_19, SCENARIO_20,
        SCENARIO_21, SCENARIO_22, SCENARIO_23, SCENARIO_24, SCENARIO_25
    };

    // =========================================================================
    // main() — prints the testing guide and all scenarios to stdout
    // =========================================================================

    public static void main(String[] args) {
        System.out.println("========================================================================");
        System.out.println("  SCHOLAR AI ADVISOR — CONVERSATION SCENARIOS (25 total)");
        System.out.println("  Generated: " + java.time.LocalDate.now());
        System.out.println("========================================================================");
        System.out.println();
        System.out.println(TESTING_GUIDE);
        System.out.println();
        System.out.println("========================================================================");
        System.out.println("  SCENARIOS");
        System.out.println("========================================================================");
        System.out.println();

        for (int i = 0; i < ALL_SCENARIOS.length; i++) {
            System.out.printf("--- SCENARIO %d of %d ----%n", i + 1, ALL_SCENARIOS.length);
            System.out.println(ALL_SCENARIOS[i]);
            System.out.println();
        }

        System.out.printf("========================================================================%n");
        System.out.printf("  Total scenarios: %d%n", ALL_SCENARIOS.length);
        System.out.printf("  See TESTING GUIDE above for execution instructions.%n");
        System.out.printf("========================================================================%n");
    }
}
