package com.leap.sie.service;

import com.leap.sie.common.ApiException;
import com.leap.sie.dto.engine.DecisionContext;
import com.leap.sie.dto.engine.DeterministicDecision;
import com.leap.sie.dto.llm.DecisionReasoning;
import com.leap.sie.engine.DecisionEngine;
import com.leap.sie.entity.ChatConversation;
import com.leap.sie.entity.Decision;
import com.leap.sie.entity.Student;
import com.leap.sie.entity.University;
import com.leap.sie.repository.ChatConversationRepository;
import com.leap.sie.repository.ChatMessageRepository;
import com.leap.sie.repository.DecisionRepository;
import com.leap.sie.repository.OutcomeRepository;
import com.leap.sie.repository.StudentRepository;
import com.leap.sie.repository.UniversityRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * The transactional DB boundaries for {@link DecisionService}, in a SEPARATE bean so Spring's
 * proxy applies {@code @Transactional} (self-invocation inside one bean would bypass it). This
 * is what guarantees the Claude call in {@code DecisionService.recompute} happens OUTSIDE any
 * held DB transaction (LLD §10): {@link #prepare} opens + closes a read tx, the orchestrator
 * then calls Claude with no tx open, and {@link #persist} opens a fresh write tx.
 */
@Component
public class DecisionTx {

    private final StudentRepository students;
    private final DecisionRepository decisions;
    private final OutcomeRepository outcomes;
    private final SignalWeightProvider weights;
    private final UniversityRepository universities;
    private final ChatConversationRepository conversations;
    private final ChatMessageRepository messages;
    private final DecisionEngine engine = new DecisionEngine();

    public DecisionTx(StudentRepository students, DecisionRepository decisions,
                      OutcomeRepository outcomes, SignalWeightProvider weights,
                      UniversityRepository universities, ChatConversationRepository conversations,
                      ChatMessageRepository messages) {
        this.students = students;
        this.decisions = decisions;
        this.outcomes = outcomes;
        this.weights = weights;
        this.universities = universities;
        this.conversations = conversations;
        this.messages = messages;
    }

    /** Read tx: load the signal graph, build the context, run the pure engine. */
    @Transactional(readOnly = true)
    public DecisionService.Prepared prepare(String studentId, LocalDate date) {
        Student student = students.findWithSignalsById(studentId)
                .orElseThrow(() -> ApiException.notFound("Student not found: " + studentId));
        Map<String, Double> w = weights.currentWeights();

        // v2 deterministic-scorer inputs (Spine wave) — loaded here, passed I/O-free into the engine.
        List<University> catalog = universities.findAll();
        int chatMessageCount = countUserMessages(studentId);
        List<University> shortlistedUniversities = resolveShortlistedUniversities(student);

        DecisionContext ctx = ContextAssembler.assemble(student, date, w,
                outcomes.findByStudentIdOrderByAtDesc(studentId),
                chatMessageCount, shortlistedUniversities, catalog);
        DeterministicDecision det = engine.evaluate(ctx);
        int baseConfidence = engine.baseConfidence(ctx, det);
        return new DecisionService.Prepared(ctx, det, baseConfidence);
    }

    /** Count USER chat messages for the student (conversation depth signal). */
    private int countUserMessages(String studentId) {
        return conversations.findByStudentId(studentId)
                .map(ChatConversation::getId)
                .map(messages::findByConversationIdOrderBySeqAsc)
                .map(list -> (int) list.stream()
                        .filter(m -> "USER".equalsIgnoreCase(m.getRole()))
                        .count())
                .orElse(0);
    }

    /** Resolve the student's non-removed shortlisted colleges to their {@link University} rows. */
    private static List<University> resolveShortlistedUniversities(Student student) {
        java.util.Map<String, University> byId = new java.util.LinkedHashMap<>();
        if (student != null && student.getShortlist() != null) {
            student.getShortlist().forEach(sc -> {
                if (!sc.isRemoved() && sc.getCourse() != null && sc.getCourse().getUniversity() != null) {
                    University u = sc.getCourse().getUniversity();
                    byId.putIfAbsent(u.getId(), u);
                }
            });
        }
        return new java.util.ArrayList<>(byId.values());
    }

    /** Write tx: upsert the {@code Decision} snapshot for (student, date). */
    @Transactional
    public Decision persist(String studentId, LocalDate date, DeterministicDecision det,
                            DecisionReasoning reasoning, int blendedConfidence, String model) {
        Student student = students.findById(studentId)
                .orElseThrow(() -> ApiException.notFound("Student not found: " + studentId));
        Decision decision = decisions.findByStudentIdAndForDate(studentId, date)
                .orElseGet(Decision::new);
        decision.setStudent(student);
        decision.setForDate(date);
        DecisionMapper.apply(decision, det, reasoning, blendedConfidence, model);
        if (decision.getCreatedAt() == null) {
            decision.setCreatedAt(Instant.now());
        }
        return decisions.save(decision);
    }

    @Transactional(readOnly = true)
    public java.util.Optional<Decision> find(String studentId, LocalDate date) {
        return decisions.findByStudentIdAndForDate(studentId, date);
    }
}
