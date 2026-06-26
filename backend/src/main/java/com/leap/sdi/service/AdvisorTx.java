package com.leap.sdi.service;

import com.leap.sdi.common.ApiException;
import com.leap.sdi.dto.llm.ConversationSignals;
import com.leap.sdi.entity.ChatConversation;
import com.leap.sdi.entity.ChatMessage;
import com.leap.sdi.entity.Student;
import com.leap.sdi.entity.StudentInsight;
import com.leap.sdi.entity.University;
import com.leap.sdi.dto.llm.AdvisorTurnResult;
import com.leap.sdi.repository.ChatConversationRepository;
import com.leap.sdi.repository.ChatMessageRepository;
import com.leap.sdi.repository.StudentInsightRepository;
import com.leap.sdi.repository.StudentRepository;
import com.leap.sdi.repository.UniversityRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Transactional boundaries for {@link AdvisorService} (separate bean → proxied tx). Loads the
 * conversation context in a read tx (so the live {@code advisorTurn} Claude call runs outside any
 * held tx, LLD §10), then appends the USER+ASSISTANT messages and upserts the extracted
 * conversation signals into {@code StudentInsight} in a write tx.
 */
@Component
public class AdvisorTx {

    private final StudentRepository students;
    private final ChatConversationRepository conversations;
    private final ChatMessageRepository messages;
    private final StudentInsightRepository insights;
    private final UniversityRepository universities;

    public AdvisorTx(StudentRepository students, ChatConversationRepository conversations,
                     ChatMessageRepository messages, StudentInsightRepository insights,
                     UniversityRepository universities) {
        this.students = students;
        this.conversations = conversations;
        this.messages = messages;
        this.insights = insights;
        this.universities = universities;
    }

    /** Find (or create) the single conversation for a student. */
    @Transactional
    public ChatConversation ensureConversation(String studentId) {
        return conversations.findByStudentId(studentId).orElseGet(() -> {
            Student student = students.findById(studentId)
                    .orElseThrow(() -> ApiException.notFound("Student not found: " + studentId));
            ChatConversation conv = new ChatConversation();
            conv.setStudent(student);
            conv.setStartedAt(Instant.now());
            return conversations.save(conv);
        });
    }

    @Transactional(readOnly = true)
    public List<ChatMessage> history(String conversationId) {
        return messages.findByConversationIdOrderBySeqAsc(conversationId);
    }

    /** Detached snapshot of the student's insight for the Claude payload. */
    @Transactional(readOnly = true)
    public StudentInsight insightSnapshot(String studentId) {
        StudentInsight in = insights.findByStudentId(studentId).orElse(null);
        if (in != null) {
            in.getConversationSummary(); // touch before detachment
        }
        return in;
    }

    /** A small, relevant catalog slice for grounding (prefers the student's selected country). */
    @Transactional(readOnly = true)
    public List<University> relevantUniversities(String studentId) {
        StudentInsight in = insights.findByStudentId(studentId).orElse(null);
        String country = in != null ? in.getSelectedCountry() : null;
        List<University> all = universities.findAll();
        all.sort(Comparator.comparing(u -> u.getRanking() == null ? Integer.MAX_VALUE : u.getRanking()));
        List<University> picked = new ArrayList<>();
        if (country != null) {
            all.stream().filter(u -> country.equalsIgnoreCase(u.getCountry())).limit(8).forEach(picked::add);
        }
        if (picked.size() < 8) {
            all.stream().filter(u -> !picked.contains(u)).limit(8 - picked.size()).forEach(picked::add);
        }
        return picked;
    }

    /**
     * Human-readable labels for courses the student has shortlisted or liked, e.g.
     * "MS Computer Science @ University of Toronto, Canada (₹30 LPA/yr, IELTS 6.5+)".
     * The AI advisor uses these to answer questions about the student's own shortlist.
     */
    @Transactional(readOnly = true)
    public List<String> shortlistedCourseLabels(String studentId) {
        com.leap.sdi.entity.Student student = students.findWithSignalsById(studentId).orElse(null);
        if (student == null) {
            return List.of();
        }
        List<String> labels = new ArrayList<>();
        // Active shortlist first
        for (com.leap.sdi.entity.ShortlistCollege sc : safeList(student.getShortlist())) {
            if (!sc.isRemoved() && sc.getCourse() != null) {
                labels.add(courseLabel(sc.getCourse(), "shortlisted"));
            }
        }
        // Liked courses (not already in shortlist by course id)
        java.util.Set<String> seen = new java.util.HashSet<>();
        for (com.leap.sdi.entity.ShortlistCollege sc : safeList(student.getShortlist())) {
            if (sc.getCourse() != null) seen.add(sc.getCourse().getId());
        }
        for (com.leap.sdi.entity.LikedCourse lc : safeList(student.getLikedCourses())) {
            if (lc.getCourse() != null && !seen.contains(lc.getCourse().getId())) {
                labels.add(courseLabel(lc.getCourse(), "exploring"));
                seen.add(lc.getCourse().getId());
            }
        }
        return labels;
    }

    private static String courseLabel(com.leap.sdi.entity.Course c, String status) {
        StringBuilder sb = new StringBuilder();
        if (c.getDegreeLevel() != null) sb.append(c.getDegreeLevel()).append(' ');
        if (c.getName() != null) sb.append(c.getName());
        com.leap.sdi.entity.University u = c.getUniversity();
        if (u != null) {
            sb.append(" @ ").append(u.getName());
            if (u.getCountry() != null) sb.append(", ").append(u.getCountry());
        }
        if (c.getTuitionLpa() != null) sb.append(" (₹").append(c.getTuitionLpa()).append(" LPA/yr)");
        if (u != null && u.getRequiredExam() != null) {
            sb.append(" [").append(u.getRequiredExam());
            if (u.getMinScore() != null) sb.append(' ').append(u.getMinScore());
            sb.append(']');
        }
        sb.append(" — ").append(status);
        return sb.toString();
    }

    private static <T> List<T> safeList(List<T> list) {
        return list == null ? List.of() : list;
    }

    /**
     * Append the USER message and the ASSISTANT reply (with per-turn control), upsert the
     * extracted conversation signals into the student's {@code StudentInsight}, merge the profile,
     * and return the MERGED profile (so the caller can match opportunities against it).
     */
    @Transactional
    public com.leap.sdi.dto.llm.StudentProfile recordTurn(String conversationId, String studentId,
                           String userText, AdvisorTurnResult result) {
        ChatConversation conv = conversations.findById(conversationId)
                .orElseThrow(() -> ApiException.notFound("Conversation not found: " + conversationId));
        int nextSeq = messages.findByConversationIdOrderBySeqAsc(conversationId).stream()
                .map(ChatMessage::getSeq).filter(java.util.Objects::nonNull)
                .max(Comparator.naturalOrder()).orElse(0) + 1;

        ChatMessage user = new ChatMessage();
        user.setConversation(conv);
        user.setRole("USER");
        user.setContent(userText);
        user.setSeq(nextSeq);
        user.setAt(Instant.now());
        messages.save(user);

        ChatMessage assistant = new ChatMessage();
        assistant.setConversation(conv);
        assistant.setRole("ASSISTANT");
        assistant.setContent(result.reply());
        assistant.setSeq(nextSeq + 1);
        assistant.setAt(Instant.now());
        assistant.setAnswerConfidence(result.answerConfidence());
        assistant.setRecommendCounsellor(result.recommendCounsellor());
        assistant.setRecommendationStrength(result.recommendationStrength());
        messages.save(assistant);

        return upsertInsight(studentId, result.signals(), result.profile());
    }

    /** Upsert signals + merge the profile; returns the merged {@link com.leap.sdi.dto.llm.StudentProfile}. */
    private com.leap.sdi.dto.llm.StudentProfile upsertInsight(String studentId, ConversationSignals s,
                              com.leap.sdi.dto.llm.StudentProfile profile) {
        // DEMO-MODE intelligence extension: merge the profile even on a turn with no concern signals.
        if (s == null && profile == null) {
            return null;
        }
        StudentInsight in = insights.findByStudentId(studentId).orElseGet(() -> {
            Student student = students.findById(studentId)
                    .orElseThrow(() -> ApiException.notFound("Student not found: " + studentId));
            StudentInsight fresh = new StudentInsight();
            fresh.setStudent(student);
            return fresh;
        });
        // Merge the new turn's profile into the stored one (non-null wins).
        if (profile != null) {
            in.setProfile(com.leap.sdi.dto.llm.StudentProfile.merge(in.getProfile(), profile));
        }
        if (s == null) {
            in.setUpdatedAt(Instant.now());
            insights.save(in);
            return in.getProfile();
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
        return in.getProfile();
    }

    /**
     * DEMO-MODE intelligence extension: match a Leap product opportunity for the student against
     * their target universities + the given (merged) profile. Read tx — runs the pure
     * {@code OpportunityEngine}. Returns {@code null} when nothing is contextually relevant.
     */
    @Transactional(readOnly = true)
    public com.leap.sdi.dto.engine.ProductOpportunity recommendedOpportunity(
            String studentId, com.leap.sdi.dto.llm.StudentProfile profile) {
        Student student = students.findWithSignalsById(studentId).orElse(null);
        if (student == null) {
            return null;
        }
        // Touch lazy uni links so IntelligenceInputs can read them in this read tx.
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
        List<University> catalog = universities.findAll();
        IntelligenceInputs.Bundle intel = IntelligenceInputs.compute(student, profile, catalog);
        return intel.opportunities().isEmpty() ? null : intel.opportunities().get(0);
    }
}
