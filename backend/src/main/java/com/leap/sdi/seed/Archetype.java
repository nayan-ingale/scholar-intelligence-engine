package com.leap.sdi.seed;

import com.leap.sdi.common.enums.ConcernLevel;
import com.leap.sdi.common.enums.LeadQuality;
import com.leap.sdi.common.enums.Stage;
import com.leap.sdi.dto.llm.StudentProfile;

import java.util.List;

/**
 * One seeded student story (blueprint §6). Carries the profile, the funnel state to drive the
 * journey to, the exploration/behaviour shape, the conversation-signal profile (seeded so the
 * engine produces the expected band/blocker even without a live pre-warm), an authored
 * {@link StudentProfile} (DEMO-MODE intelligence extension — demo data, like the journey), and the
 * authored chat transcript ({@code ConversationScript} writes it).
 *
 * @param scriptedSignals the seeded conversation signals — when a key is present these are
 *                        overwritten by REAL Claude extraction at pre-warm; when absent they keep
 *                        the demo legible. They are demo data, NOT mocked reasoning.
 * @param scriptedProfile the authored {@link StudentProfile} (DEMO-MODE intelligence extension) —
 *                        also overwritten/merged by live extraction when keyed; demo data, not
 *                        mocked reasoning. Leave 1–2 fields null per student so "missing info" shows.
 * @param scriptedReasoning the authored Claude-prose parts of the decision narrative (HYBRID
 *                        offline fallback) — persisted on the {@code Decision} ONLY when no API key
 *                        is present, so the counsellor's decision card reads completely offline.
 *                        When a key IS present the live {@code reason} call overwrites these. Demo
 *                        seed DATA (like the transcript), not mocked live reasoning; the deterministic
 *                        readiness/band/contributions/blocker/owner/channel still come from the engine.
 * @param scriptedBrief   the authored Claude-prose parts of the counsellor AI Brief (HYBRID offline
 *                        fallback) — persisted ONLY when no API key is present so the AI Brief renders
 *                        offline. When a key IS present the live {@code prepareMeeting} call overwrites
 *                        these. The engine still owns profile/expectationGap/opportunities/alternatives.
 */
public record Archetype(
        String key,
        String name,
        String email,
        String targetCountry,
        String targetCourse,
        String degreeLevel,
        double budgetLpa,
        Stage stage,
        LeadQuality leadQuality,
        // Behaviour shape
        int shortlistCount,
        int likedCount,
        int removedCount,
        int documentsCount,
        int paymentsCount,
        boolean hasFinancing,
        boolean booked,
        boolean attended,
        // Exploration signals
        int viewedCount,
        int comparedCount,
        int filtersCount,
        // Conversation signal profile
        ScriptedSignals scriptedSignals,
        // Authored student profile (DEMO-MODE intelligence extension)
        StudentProfile scriptedProfile,
        // Authored Claude-prose fallbacks (HYBRID offline path; overwritten by live Claude when keyed)
        ScriptedReasoning scriptedReasoning,
        ScriptedBrief scriptedBrief,
        // Authored transcript (USER/ASSISTANT pairs, in order)
        List<Turn> transcript
) {

    /** A single transcript turn. */
    public record Turn(String role, String content) {
    }

    /**
     * Authored Claude-prose for the decision narrative — the parts the live {@code reason} call
     * would write (HYBRID offline fallback). The deterministic {@code readiness}/{@code band}/
     * {@code contributions} and the candidate {@code blocker}/{@code owner}/{@code channel} are NOT
     * here — they always come from the engine; this only carries the prose woven around them.
     *
     * @param blockerEvidence one-line, signal-grounded evidence for the (engine) primary blocker
     * @param talkingPoints   3–5 concrete things for the counsellor to raise
     * @param nextBestAction  the single most important next step
     * @param whatsappDraft   a ready-to-send WhatsApp message in the student's context
     * @param reasoning       a 2–3 sentence narrative tying the score + blocker + NBA together
     * @param confidence      Claude's self-rated confidence 0–100 (blended with the engine base)
     */
    public record ScriptedReasoning(
            String blockerEvidence,
            List<String> talkingPoints,
            String nextBestAction,
            String whatsappDraft,
            String reasoning,
            int confidence
    ) {
    }

    /**
     * Authored Claude-prose for the counsellor AI Brief — the parts the live {@code prepareMeeting}
     * call would write (HYBRID offline fallback). The engine-owned {@code profile}/
     * {@code expectationGap}/{@code opportunities}/{@code alternativeUniversities} are NOT here —
     * they are computed by the engine at persist time and forced onto the brief.
     *
     * @param studentSnapshot      1–2 line at-a-glance snapshot (profile + intent + gap)
     * @param conversationSummary  2–3 sentence summary so a counsellor "gets" the student fast
     * @param studentGoals         what the student is trying to achieve
     * @param mainConcerns         the worries surfaced in the conversation
     * @param recommendedOpening   how to open the call given where the student is
     * @param thingsNotToRepeat    points the AI advisor already covered (don't re-explain)
     * @param talkingPoints        what the counsellor should focus the conversation on
     * @param nextBestAction       the single most important next step
     * @param questionsAlreadyAsked questions the student already asked the AI advisor
     */
    public record ScriptedBrief(
            String studentSnapshot,
            String conversationSummary,
            List<String> studentGoals,
            List<String> mainConcerns,
            String recommendedOpening,
            List<String> thingsNotToRepeat,
            List<String> talkingPoints,
            String nextBestAction,
            List<String> questionsAlreadyAsked
    ) {
    }

    /** The seeded conversation-signal profile (demo data; replaced by live extraction when keyed). */
    public record ScriptedSignals(
            boolean scholarshipInterest,
            ConcernLevel financialConcern,
            ConcernLevel roiConcern,
            ConcernLevel visaConcern,
            ConcernLevel placementConcern,
            ConcernLevel countryConcern,
            ConcernLevel courseFitConcern,
            String countryPreference,
            String coursePreference,
            int trustLevel,
            int confidenceLevel,
            int engagementLevel,
            String conversationSummary
    ) {
    }
}
