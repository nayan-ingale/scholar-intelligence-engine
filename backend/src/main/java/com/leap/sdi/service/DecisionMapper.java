package com.leap.sdi.service;

import com.leap.sdi.dto.engine.DeterministicDecision;
import com.leap.sdi.dto.engine.SignalContribution;
import com.leap.sdi.dto.llm.AiBrief;
import com.leap.sdi.dto.llm.DecisionReasoning;
import com.leap.sdi.dto.response.AiBriefResponse;
import com.leap.sdi.dto.response.DecisionResponse;
import com.leap.sdi.entity.AiBriefData;
import com.leap.sdi.entity.Decision;
import com.leap.sdi.entity.SignalContributionData;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/** Mapping helpers between engine/LLM records, the {@code Decision} entity, and the FE DTOs. */
public final class DecisionMapper {

    private DecisionMapper() {
    }

    /** Fill a {@code Decision} entity from the engine output + Claude reasoning. Confidence is blended. */
    public static void apply(Decision d, DeterministicDecision det, DecisionReasoning r,
                             int blendedConfidence, String model) {
        d.setReadiness(det.readiness());
        d.setReadinessBand(det.band());
        d.setContributions(toContributionData(det.contributions()));
        d.setInterest(det.interest());
        d.setTrust(det.trust());
        d.setProfileFit(det.profileFit());

        if (r != null) {
            d.setPrimaryBlocker(r.primaryBlocker());
            d.setBlockerEvidence(r.blockerEvidence());
            d.setRecommendedOwner(r.recommendedOwner());
            d.setRecommendedChannel(r.recommendedChannel());
            d.setTalkingPoints(r.talkingPoints() == null ? new ArrayList<>() : new ArrayList<>(r.talkingPoints()));
            d.setNextBestAction(r.nextBestAction());
            d.setWhatsappDraft(r.whatsappDraft());
            d.setExpectedMilestone(r.expectedMilestone());
            d.setReasoning(r.reasoning());
            d.setConfidence(blendedConfidence);
        } else {
            // No Claude reasoning yet (no-key path): persist the engine's candidate so the row is useful.
            d.setPrimaryBlocker(det.candidateBlocker());
            d.setBlockerEvidence(det.blockerEvidence());
            d.setRecommendedOwner(det.candidateOwner());
            d.setRecommendedChannel(det.candidateChannel());
            d.setTalkingPoints(new ArrayList<>());
            d.setConfidence(blendedConfidence);
        }
        d.setModel(model);
    }

    public static List<SignalContributionData> toContributionData(List<SignalContribution> in) {
        List<SignalContributionData> out = new ArrayList<>();
        if (in != null) {
            in.forEach(c -> out.add(new SignalContributionData(c.signal(), c.points())));
        }
        return out;
    }

    public static List<SignalContribution> toContributions(List<SignalContributionData> in) {
        List<SignalContribution> out = new ArrayList<>();
        if (in != null) {
            in.forEach(c -> out.add(new SignalContribution(c.getSignal(), c.getPoints())));
        }
        return out;
    }

    public static DecisionResponse toResponse(Decision d) {
        DecisionReasoning reasoning = new DecisionReasoning(
                d.getPrimaryBlocker(),
                d.getBlockerEvidence(),
                d.getRecommendedOwner(),
                d.getRecommendedChannel(),
                d.getTalkingPoints() == null ? List.of() : d.getTalkingPoints(),
                d.getNextBestAction(),
                d.getWhatsappDraft(),
                d.getExpectedMilestone(),
                d.getReasoning(),
                d.getConfidence()
        );
        return new DecisionResponse(
                d.getStudent() != null ? d.getStudent().getId() : null,
                d.getForDate(),
                d.getReadiness(),
                d.getReadinessBand(),
                toContributions(d.getContributions()),
                reasoning,
                d.getCreatedAt() != null ? d.getCreatedAt() : Instant.now()
        );
    }

    /** Map the live {@code AiBrief} record into the persisted {@code AiBriefData} POJO. */
    public static AiBriefData toData(AiBrief b) {
        AiBriefData data = new AiBriefData();
        data.setSummary(b.conversationSummary());
        data.setGoals(list(b.studentGoals()));
        data.setMainConcerns(list(b.mainConcerns()));
        data.setBehaviourSummary(b.behaviourSummary());
        data.setQuestionsAlreadyAsked(list(b.questionsAlreadyAsked()));
        data.setRecommendedOpening(b.recommendedOpening());
        data.setThingsNotToRepeat(list(b.thingsNotToRepeat()));
        data.setTalkingPoints(list(b.talkingPoints()));
        data.setNextBestAction(b.nextBestAction());
        // DEMO-MODE intelligence extension (additive).
        data.setStudentSnapshot(b.studentSnapshot());
        data.setProfile(b.profile());
        data.setExpectationGap(b.expectationGap());
        data.setAlternativeUniversities(b.alternativeUniversities() == null
                ? new java.util.ArrayList<>() : new java.util.ArrayList<>(b.alternativeUniversities()));
        data.setOpportunities(b.opportunities() == null
                ? new java.util.ArrayList<>() : new java.util.ArrayList<>(b.opportunities()));
        return data;
    }

    public static AiBriefResponse toBriefResponse(String studentId, AiBriefData data) {
        return toBriefResponse(studentId, data, null);
    }

    public static AiBriefResponse toBriefResponse(String studentId, AiBriefData data, Instant preparedAt) {
        if (data == null) {
            return null;
        }
        return new AiBriefResponse(
                studentId,
                data.getSummary(),
                data.getGoals(),
                data.getMainConcerns(),
                data.getBehaviourSummary(),
                data.getQuestionsAlreadyAsked(),
                data.getRecommendedOpening(),
                data.getThingsNotToRepeat(),
                data.getTalkingPoints(),
                data.getNextBestAction(),
                // DEMO-MODE intelligence extension (additive).
                data.getStudentSnapshot(),
                data.getProfile(),
                data.getExpectationGap(),
                data.getAlternativeUniversities(),
                data.getOpportunities(),
                preparedAt
        );
    }

    private static List<String> list(List<String> in) {
        return in == null ? new ArrayList<>() : new ArrayList<>(in);
    }
}
