package com.leap.sdi.service;

import com.leap.sdi.common.ApiException;
import com.leap.sdi.dto.llm.AdvisorTurnResult;
import com.leap.sdi.dto.response.AdvisorSignalsDigest;
import com.leap.sdi.dto.response.AdvisorTurnResponse;
import com.leap.sdi.entity.ChatConversation;
import com.leap.sdi.entity.ChatMessage;
import com.leap.sdi.entity.StudentInsight;
import com.leap.sdi.entity.University;
import com.leap.sdi.common.enums.RecommendationStrength;
import com.leap.sdi.llm.AiGateway;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * The student AI Advisor (LLD §10): a single persistent conversation per student. Each turn:
 * load history + insight + relevant catalog → {@code AiGateway.advisorTurn} (one structured
 * live call, OUTSIDE any held tx) → append USER+ASSISTANT messages + upsert the extracted
 * conversation signals → return the FE-safe reply + CTA recommendation. Live only — never mocked.
 */
@Service
public class AdvisorService {

    private final AdvisorTx tx;
    private final AiGateway claude;

    public AdvisorService(AdvisorTx tx, AiGateway claude) {
        this.tx = tx;
        this.claude = claude;
    }

    /** The one persistent conversation (created on first access) + its message history. */
    public Conversation getConversation(String studentId) {
        ChatConversation conv = tx.ensureConversation(studentId);
        // Read the student's CURRENT persisted conversation signals so the FE panel can hydrate on
        // load. Null when no signals exist yet (no-key path) → the FE shows its shimmer.
        StudentInsight insight = tx.insightSnapshot(studentId);
        // DEMO-MODE intelligence extension: match the opportunity off the persisted profile so the
        // "Learn with Leap" card hydrates on load too (null when not relevant).
        com.leap.sdi.dto.llm.StudentProfile profile = insight == null ? null : insight.getProfile();
        com.leap.sdi.dto.engine.ProductOpportunity opportunity =
                tx.recommendedOpportunity(studentId, profile);
        return new Conversation(conv.getId(), tx.history(conv.getId()), insight, opportunity);
    }

    /** Process one advisor turn for the conversation. */
    public AdvisorTurnResponse turn(String conversationId, String studentId, String text) {
        if (!claude.isAvailable()) {
            // Live-only product: without the gateway configured we cannot generate a real reply.
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE,
                    "AI Advisor needs the AI Gateway configured (AI_BASE_URL + AI_API_KEY) — replies are live only.");
        }

        List<ChatMessage> history = tx.history(conversationId);
        StudentInsight insight = tx.insightSnapshot(studentId);
        List<University> context = tx.relevantUniversities(studentId);
        List<String> shortlistedCourses = tx.shortlistedCourseLabels(studentId);

        AdvisorTurnResult result = claude.advisorTurn(history, insight, context, shortlistedCourses, text);

        // Persist + merge; the merged profile drives the live Student Profile panel + opportunity match.
        com.leap.sdi.dto.llm.StudentProfile mergedProfile =
                tx.recordTurn(conversationId, studentId, text, result);
        // DEMO-MODE intelligence extension: match a Leap product opportunity (null when not relevant).
        com.leap.sdi.dto.engine.ProductOpportunity opportunity =
                tx.recommendedOpportunity(studentId, mergedProfile);

        RecommendationStrength strength = result.recommendationStrength() == null
                ? RecommendationStrength.NONE : result.recommendationStrength();
        // OPTIONAL additive seam: surface the AI's already-computed conversation signals + the live
        // profile + missing-field labels + the matched opportunity to the FE panel. No new state.
        AdvisorSignalsDigest signals = AdvisorSignalsDigest.from(result.signals(), mergedProfile, opportunity);
        return new AdvisorTurnResponse(result.reply(), result.recommendCounsellor(), strength,
                signals, opportunity);
    }

    /**
     * Lightweight conversation view for the FE (incl. the current persisted insight, may be null,
     * and the matched {@code recommendedOpportunity}, may be null — DEMO-MODE extension).
     */
    public record Conversation(String conversationId, List<ChatMessage> messages, StudentInsight insight,
                               com.leap.sdi.dto.engine.ProductOpportunity recommendedOpportunity) {
    }
}
