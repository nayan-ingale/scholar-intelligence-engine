package com.leap.sdi.seed;

import com.leap.sdi.dto.llm.AdvisorTurnResult;
import com.leap.sdi.dto.llm.ConversationSignals;
import com.leap.sdi.entity.ChatConversation;
import com.leap.sdi.entity.ChatMessage;
import com.leap.sdi.entity.StudentInsight;
import com.leap.sdi.entity.University;
import com.leap.sdi.llm.AiGateway;
import com.leap.sdi.repository.ChatConversationRepository;
import com.leap.sdi.repository.ChatMessageRepository;
import com.leap.sdi.repository.StudentInsightRepository;
import com.leap.sdi.repository.UniversityRepository;
import com.leap.sdi.service.AiBriefService;
import com.leap.sdi.service.DecisionService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Per-student REAL AI pre-warm (LLD §20.5), invoked in parallel by {@link DataSeeder}. For each
 * student: run a live {@code advisorTurn} extraction over the seeded transcript and persist the
 * real {@code ConversationSignals} into {@code StudentInsight} (so even seeded signals are real
 * AI output), then {@code DecisionService.recompute} (live {@code decisionReasoning}) and
 * {@code AiBriefService.prepare} (live {@code aiBriefPreparation}). AI calls happen outside any held
 * DB tx (the services + the small extraction-save tx open/close their own).
 */
@Component
public class Prewarmer {

    private static final Logger log = LoggerFactory.getLogger(Prewarmer.class);

    private final AiGateway claude;
    private final DecisionService decisionService;
    private final AiBriefService aiBriefService;
    private final PrewarmTx tx;

    public Prewarmer(AiGateway claude, DecisionService decisionService,
                     AiBriefService aiBriefService, PrewarmTx tx) {
        this.claude = claude;
        this.decisionService = decisionService;
        this.aiBriefService = aiBriefService;
        this.tx = tx;
    }

    /** Pre-warm one student end-to-end (extraction → decision → AI brief). */
    public void prewarmOne(String studentId, LocalDate date) {
        try {
            extractSignals(studentId);
            decisionService.recompute(studentId, date);
            aiBriefService.prepare(studentId, date);
        } catch (RuntimeException e) {
            log.warn("Pre-warm failed for student {}: {} (will compute live on first view).",
                    studentId, e.getMessage());
        }
    }

    /** Live conversation-signal extraction over the seeded transcript → persist into the insight. */
    private void extractSignals(String studentId) {
        PrewarmTx.ExtractInput in = tx.loadForExtraction(studentId);
        if (in == null || in.lastUserText() == null) {
            return; // nothing to extract from
        }
        AdvisorTurnResult result = claude.advisorTurn(in.priorHistory(), in.insight(), in.context(),
                List.of(), in.lastUserText());
        if (result != null && (result.signals() != null || result.profile() != null)) {
            // DEMO-MODE intelligence extension: persist the extracted profile alongside the signals.
            tx.persistSignals(studentId, result.signals(), result.profile());
        }
    }

    /** Transactional boundary for the extraction's load + save (Claude call happens between). */
    @Component
    public static class PrewarmTx {

        private final StudentInsightRepository insights;
        private final ChatConversationRepository conversations;
        private final ChatMessageRepository messages;
        private final UniversityRepository universities;

        public PrewarmTx(StudentInsightRepository insights, ChatConversationRepository conversations,
                         ChatMessageRepository messages, UniversityRepository universities) {
            this.insights = insights;
            this.conversations = conversations;
            this.messages = messages;
            this.universities = universities;
        }

        @Transactional(readOnly = true)
        public ExtractInput loadForExtraction(String studentId) {
            StudentInsight insight = insights.findByStudentId(studentId).orElse(null);
            if (insight != null) {
                insight.getConversationSummary();
            }
            List<ChatMessage> all = conversations.findByStudentId(studentId)
                    .map(ChatConversation::getId)
                    .map(messages::findByConversationIdOrderBySeqAsc)
                    .orElseGet(List::of);

            // Find the last USER message; history = everything before it.
            String lastUser = null;
            int lastUserIdx = -1;
            for (int i = all.size() - 1; i >= 0; i--) {
                if ("USER".equalsIgnoreCase(all.get(i).getRole())) {
                    lastUser = all.get(i).getContent();
                    lastUserIdx = i;
                    break;
                }
            }
            List<ChatMessage> prior = lastUserIdx > 0 ? new ArrayList<>(all.subList(0, lastUserIdx))
                    : new ArrayList<>();

            String country = insight != null ? insight.getSelectedCountry() : null;
            List<University> all2 = universities.findAll();
            all2.sort(Comparator.comparing(u -> u.getRanking() == null ? Integer.MAX_VALUE : u.getRanking()));
            List<University> context = new ArrayList<>();
            if (country != null) {
                all2.stream().filter(u -> country.equalsIgnoreCase(u.getCountry())).limit(8)
                        .forEach(context::add);
            }
            if (context.size() < 8) {
                all2.stream().filter(u -> !context.contains(u)).limit(8 - context.size())
                        .forEach(context::add);
            }
            return new ExtractInput(insight, prior, context, lastUser);
        }

        @Transactional
        public void persistSignals(String studentId, ConversationSignals s,
                                  com.leap.sdi.dto.llm.StudentProfile profile) {
            StudentInsight in = insights.findByStudentId(studentId).orElse(null);
            if (in == null) {
                return;
            }
            // DEMO-MODE intelligence extension: merge the extracted profile (non-null wins).
            if (profile != null) {
                in.setProfile(com.leap.sdi.dto.llm.StudentProfile.merge(in.getProfile(), profile));
            }
            if (s == null) {
                in.setUpdatedAt(Instant.now());
                insights.save(in);
                return;
            }
            in.setScholarshipInterest(s.scholarshipInterest());
            in.setFinancialConcern(s.financialConcern());
            in.setRoiConcern(s.roiConcern());
            in.setVisaConcern(s.visaConcern());
            in.setPlacementConcern(s.placementConcern());
            in.setCountryConcern(s.countryConcern());
            in.setCourseFitConcern(s.courseFitConcern());
            if (s.countryPreference() != null && !s.countryPreference().isBlank()) {
                in.setCountryPreference(s.countryPreference());
            }
            if (s.coursePreference() != null && !s.coursePreference().isBlank()) {
                in.setCoursePreference(s.coursePreference());
            }
            in.setTrustLevel(s.trustLevel());
            in.setConfidenceLevel(s.confidenceLevel());
            in.setEngagementLevel(s.engagementLevel());
            if (s.conversationSummary() != null && !s.conversationSummary().isBlank()) {
                in.setConversationSummary(s.conversationSummary());
            }
            in.setUpdatedAt(Instant.now());
            insights.save(in);
        }

        /** Loaded extraction input: insight + prior history + catalog + the last user message. */
        public record ExtractInput(StudentInsight insight, List<ChatMessage> priorHistory,
                                   List<University> context, String lastUserText) {
        }
    }
}
