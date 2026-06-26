package com.leap.sdi.service;

import com.leap.sdi.common.ApiException;
import com.leap.sdi.dto.engine.DeterministicDecision;
import com.leap.sdi.dto.llm.AiBrief;
import com.leap.sdi.dto.llm.DecisionReasoning;
import com.leap.sdi.dto.llm.StudentProfile;
import com.leap.sdi.entity.AiBriefData;
import com.leap.sdi.entity.ChatConversation;
import com.leap.sdi.entity.ChatMessage;
import com.leap.sdi.entity.Decision;
import com.leap.sdi.entity.Student;
import com.leap.sdi.entity.StudentInsight;
import com.leap.sdi.entity.University;
import com.leap.sdi.llm.MeetingContext;
import com.leap.sdi.repository.ChatConversationRepository;
import com.leap.sdi.repository.ChatMessageRepository;
import com.leap.sdi.repository.DecisionRepository;
import com.leap.sdi.repository.StudentRepository;
import com.leap.sdi.repository.UniversityRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

/**
 * Transactional boundaries for {@link AiBriefService}, in a SEPARATE bean so {@code @Transactional}
 * is proxied (self-invocation would bypass it) — guaranteeing the {@code prepareMeeting} Claude
 * call runs outside any held DB tx (LLD §10).
 */
@Component
public class AiBriefTx {

    private final StudentRepository students;
    private final DecisionRepository decisions;
    private final ChatConversationRepository conversations;
    private final ChatMessageRepository messages;
    private final UniversityRepository universities;

    public AiBriefTx(StudentRepository students, DecisionRepository decisions,
                     ChatConversationRepository conversations, ChatMessageRepository messages,
                     UniversityRepository universities) {
        this.students = students;
        this.decisions = decisions;
        this.conversations = conversations;
        this.messages = messages;
        this.universities = universities;
    }

    @Transactional(readOnly = true)
    public AiBriefData existingBrief(String studentId, LocalDate date) {
        return decisions.findByStudentIdAndForDate(studentId, date)
                .map(Decision::getAiBrief)
                .orElse(null);
    }

    /** Assemble the meeting context from the transcript + insight + the latest decision. */
    @Transactional(readOnly = true)
    public MeetingContext loadMeetingContext(String studentId, LocalDate date) {
        // findWithSignalsById so the shortlist/liked collections initialise for IntelligenceInputs.
        Student student = students.findWithSignalsById(studentId)
                .orElseThrow(() -> ApiException.notFound("Student not found: " + studentId));
        StudentInsight insight = student.getInsight();
        StudentProfile profile = null;
        if (insight != null) {
            insight.getConversationSummary(); // touch to initialise before detachment
            profile = insight.getProfile();
        }
        // Touch lazy collections so IntelligenceInputs can read them inside this read tx.
        student.getShortlist().forEach(sc -> {
            if (sc.getCourse() != null && sc.getCourse().getUniversity() != null) {
                sc.getCourse().getUniversity().getName();
            }
        });
        student.getLikedCourses().forEach(lc -> {
            if (lc.getCourse() != null && lc.getCourse().getUniversity() != null) {
                lc.getCourse().getUniversity().getName();
            }
        });

        List<ChatMessage> history = conversations.findByStudentId(studentId)
                .map(ChatConversation::getId)
                .map(messages::findByConversationIdOrderBySeqAsc)
                .orElseGet(List::of);

        Decision decision = decisions.findByStudentIdAndForDate(studentId, date).orElse(null);
        DeterministicDecision det = decision == null ? null : new DeterministicDecision(
                decision.getReadiness(), decision.getReadinessBand(),
                DecisionMapper.toContributions(decision.getContributions()),
                decision.getPrimaryBlocker(), decision.getBlockerEvidence(),
                decision.getRecommendedOwner(), decision.getRecommendedChannel(),
                decision.getInterest(), decision.getTrust(), decision.getProfileFit());
        DecisionReasoning reasoning = decision == null ? null : new DecisionReasoning(
                decision.getPrimaryBlocker(), decision.getBlockerEvidence(),
                decision.getRecommendedOwner(), decision.getRecommendedChannel(),
                decision.getTalkingPoints(), decision.getNextBestAction(), decision.getWhatsappDraft(),
                decision.getExpectedMilestone(), decision.getReasoning(),
                decision == null ? 0 : decision.getConfidence());

        // DEMO-MODE intelligence extension: deterministic engine inputs for the brief.
        List<University> catalog = universities.findAll();
        IntelligenceInputs.Bundle intel = IntelligenceInputs.compute(student, profile, catalog);

        return new MeetingContext(student, history, insight, det, reasoning,
                profile, intel.expectationGap(), intel.opportunities(), intel.alternativeUniversities());
    }

    @Transactional
    public AiBriefData saveBrief(String studentId, LocalDate date, AiBrief brief, MeetingContext ctx) {
        Decision decision = decisions.findByStudentIdAndForDate(studentId, date)
                .orElseThrow(() -> ApiException.notFound("Decision not found to attach AI Brief"));
        AiBriefData data = DecisionMapper.toData(brief);
        // DEMO-MODE intelligence extension: the engine owns the deterministic facts — force the
        // engine-computed profile/gap/opportunities/alternatives (Claude only writes the prose).
        if (ctx != null) {
            data.setProfile(ctx.profile());
            data.setExpectationGap(ctx.expectationGap());
            data.setOpportunities(ctx.opportunities() == null
                    ? new java.util.ArrayList<>() : new java.util.ArrayList<>(ctx.opportunities()));
            data.setAlternativeUniversities(ctx.alternativeUniversities() == null
                    ? new java.util.ArrayList<>() : new java.util.ArrayList<>(ctx.alternativeUniversities()));
        }
        decision.setAiBrief(data);
        decisions.save(decision);
        return data;
    }
}
