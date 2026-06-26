package com.leap.sdi.engine;

import com.leap.sdi.dto.engine.DecisionContext;
import com.leap.sdi.dto.engine.DeterministicDecision;

import java.util.List;
import java.util.Map;

/**
 * Deterministic decision engine facade (LLD §12), PURE — no Spring, no I/O. Mirrors flyer's
 * {@code CriticalityScoreCalculator} + {@code PriorityActionFacadeCsp} shape.
 *
 * <p>{@link #evaluate(DecisionContext)} composes the five pure components into a
 * {@link DeterministicDecision}: the engine-owned 0–100 readiness + band, the visible
 * {@code SignalContribution} breakdown, the candidate {@code BlockerType} + evidence, and the
 * recommended {@code Owner} + {@code Channel}. Weights arrive inside the context as a
 * {@code Map<String,Double>} (loaded by the service from {@code SignalWeight}), so the engine
 * never touches the DB. {@link #baseConfidence} and {@link #candidateNbas} are exposed
 * separately so the orchestrating service can blend confidence with Claude's self-rating and
 * hand the candidate NBAs to the {@code reason} prompt.
 */
public final class DecisionEngine {

    private final ReadinessScorer scorer = new ReadinessScorer();
    private final BlockerInferencer blockerInferencer = new BlockerInferencer();
    private final NbaCandidateGenerator nbaGenerator = new NbaCandidateGenerator();
    private final OwnerChannelRouter router = new OwnerChannelRouter();
    private final ConfidenceCalculator confidenceCalculator = new ConfidenceCalculator();
    private final InterestScorer interestScorer = new InterestScorer();
    private final TrustScorer trustScorer = new TrustScorer();
    private final ProfileFitScorer profileFitScorer = new ProfileFitScorer();
    private final ConcernSeverityDeriver concernSeverityDeriver = new ConcernSeverityDeriver();

    /**
     * Evaluate the context into the deterministic decision. The {@code weights} convenience
     * overload exists for unit tests; the canonical entry takes the context (which already
     * carries {@code signalWeights}).
     */
    public DeterministicDecision evaluate(DecisionContext ctx) {
        // Spine rewire: compute the deterministic sub-scores FIRST, then feed them into readiness
        // so the whole decision is engine-owned (no AI numbers anywhere).
        InterestScorer.Scored interest = interestScorer.score(ctx);
        TrustScorer.Scored trust = trustScorer.score(ctx);
        ProfileFitScorer.Scored profileFit = profileFitScorer.score(ctx);
        ConcernSeverityDeriver.Derived derivedConcerns = concernSeverityDeriver.derive(ctx);
        int understanding = confidenceCalculator.baseConfidence(ctx, null);

        ReadinessScorer.Scored scored = scorer.score(ctx,
                interest.interest(), trust.trust(), understanding, derivedConcerns);
        BlockerInferencer.Inferred inferred = blockerInferencer.infer(ctx, scored.readiness());
        OwnerChannelRouter.Routing routing = router.route(inferred.blocker(), scored.readiness());

        return new DeterministicDecision(
                scored.readiness(),
                scored.band(),
                scored.contributions(),
                inferred.blocker(),
                inferred.evidence(),
                routing.owner(),
                routing.channel(),
                interest.interest(),
                trust.trust(),
                profileFit.profileFit()
        );
    }

    /**
     * Test/seed convenience: evaluate with an explicit weight map merged into the context.
     * Keeps the engine I/O-free while letting callers pass weights directly.
     */
    public DeterministicDecision evaluate(DecisionContext ctxWithoutWeights, Map<String, Double> weights) {
        DecisionContext withWeights = new DecisionContext(
                ctxWithoutWeights.studentId(),
                ctxWithoutWeights.forDate(),
                ctxWithoutWeights.stage(),
                ctxWithoutWeights.insight(),
                ctxWithoutWeights.shortlistCount(),
                ctxWithoutWeights.likedCount(),
                ctxWithoutWeights.removedCount(),
                ctxWithoutWeights.documentsCount(),
                ctxWithoutWeights.paymentsCount(),
                ctxWithoutWeights.hasFinancing(),
                ctxWithoutWeights.hasBooking(),
                ctxWithoutWeights.attendedAppointment(),
                ctxWithoutWeights.previousOutcomes(),
                weights,
                ctxWithoutWeights.chatMessageCount(),
                ctxWithoutWeights.shortlistedUniversities(),
                ctxWithoutWeights.catalog()
        );
        return evaluate(withWeights);
    }

    /** The engine's base confidence (0–100) for the given context + decision. */
    public int baseConfidence(DecisionContext ctx, DeterministicDecision det) {
        return confidenceCalculator.baseConfidence(ctx, det.candidateBlocker());
    }

    /** Candidate next-best-actions for the {@code reason} prompt; first element is the lead. */
    public List<String> candidateNbas(DecisionContext ctx, DeterministicDecision det) {
        return nbaGenerator.candidates(ctx.stage(), det.band(), det.candidateBlocker());
    }
}
