package com.leap.sie.controller;

import com.leap.sie.common.enums.ConcernLevel;
import com.leap.sie.dto.llm.ConversationSignals;
import com.leap.sie.dto.request.AdvisorMessageRequest;
import com.leap.sie.dto.response.AdvisorSignalsDigest;
import com.leap.sie.dto.response.AdvisorTurnResponse;
import com.leap.sie.dto.response.ChatMessageDto;
import com.leap.sie.dto.response.ConversationResponse;
import com.leap.sie.entity.ChatMessage;
import com.leap.sie.entity.StudentInsight;
import com.leap.sie.security.CurrentUser;
import com.leap.sie.service.AdvisorService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Student AI Advisor (LLD §8): {@code GET /advisor/conversation} (the one persistent thread) and
 * {@code POST /advisor/{conversationId}/message} (a live turn → FE-safe reply + CTA). STUDENT role.
 */
@RestController
@RequestMapping("/advisor")
public class AdvisorController {

    private final AdvisorService advisorService;

    public AdvisorController(AdvisorService advisorService) {
        this.advisorService = advisorService;
    }

    @GetMapping("/conversation")
    public ConversationResponse conversation(@AuthenticationPrincipal CurrentUser user) {
        AdvisorService.Conversation conv = advisorService.getConversation(user.principalId());
        List<ChatMessageDto> messages = conv.messages().stream().map(AdvisorController::toDto).toList();
        // OPTIONAL additive seam: hydrate the FE Live Intelligence Panel from the student's CURRENT
        // persisted conversation signals + profile + matched opportunity. Null when nothing exists
        // yet (no-key path) → FE shows shimmer. (DEMO-MODE intelligence extension.)
        StudentInsight insight = conv.insight();
        AdvisorSignalsDigest signals = AdvisorSignalsDigest.from(
                toSignals(insight),
                insight == null ? null : insight.getProfile(),
                conv.recommendedOpportunity());
        return new ConversationResponse(conv.conversationId(), messages, signals);
    }

    @PostMapping("/{conversationId}/message")
    public AdvisorTurnResponse message(@AuthenticationPrincipal CurrentUser user,
                                       @PathVariable String conversationId,
                                       @Valid @RequestBody AdvisorMessageRequest request) {
        return advisorService.turn(conversationId, user.principalId(), request.text());
    }

    private static ChatMessageDto toDto(ChatMessage m) {
        return new ChatMessageDto(m.getId(), m.getRole(), m.getContent(), m.getAt(),
                m.getAnswerConfidence(), m.getRecommendCounsellor(), m.getRecommendationStrength());
    }

    /**
     * Adapt the persisted {@link StudentInsight} conversation fields back into the
     * {@link ConversationSignals} shape so the SAME {@link AdvisorSignalsDigest#from} mapper (and its
     * primary-concern logic) is reused for the GET response. Returns {@code null} when no insight
     * exists yet (no-key path) so the digest stays {@code null}. Read-only — no entity mutation.
     */
    private static ConversationSignals toSignals(StudentInsight in) {
        if (in == null) {
            return null;
        }
        return new ConversationSignals(
                Boolean.TRUE.equals(in.getScholarshipInterest()),
                concern(in.getFinancialConcern()),
                concern(in.getRoiConcern()),
                concern(in.getVisaConcern()),
                concern(in.getPlacementConcern()),
                concern(in.getCountryConcern()),
                concern(in.getCourseFitConcern()),
                in.getCountryPreference(),
                in.getCoursePreference(),
                in.getTrustLevel() == null ? 0 : in.getTrustLevel(),
                in.getConfidenceLevel() == null ? 0 : in.getConfidenceLevel(),
                in.getEngagementLevel() == null ? 0 : in.getEngagementLevel(),
                in.getConversationSummary());
    }

    private static ConcernLevel concern(ConcernLevel level) {
        return level == null ? ConcernLevel.NONE : level;
    }
}
