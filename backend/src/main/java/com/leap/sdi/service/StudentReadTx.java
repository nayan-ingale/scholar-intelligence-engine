package com.leap.sdi.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.leap.sdi.common.ApiException;
import com.leap.sdi.dto.response.AiBriefResponse;
import com.leap.sdi.dto.response.DecisionResponse;
import com.leap.sdi.dto.response.OutcomeDto;
import com.leap.sdi.dto.response.StudentDetailResponse;
import com.leap.sdi.dto.response.StudentProfileDto;
import com.leap.sdi.dto.response.TimelineItem;
import com.leap.sdi.entity.AiBriefData;
import com.leap.sdi.entity.AppointmentEvent;
import com.leap.sdi.entity.ChatConversation;
import com.leap.sdi.entity.ChatMessage;
import com.leap.sdi.entity.Decision;
import com.leap.sdi.entity.LikedCourse;
import com.leap.sdi.entity.Milestone;
import com.leap.sdi.entity.Outcome;
import com.leap.sdi.entity.PaymentOrder;
import com.leap.sdi.entity.ShortlistCollege;
import com.leap.sdi.entity.Student;
import com.leap.sdi.entity.StudentInsight;
import com.leap.sdi.repository.ChatConversationRepository;
import com.leap.sdi.repository.ChatMessageRepository;
import com.leap.sdi.repository.StudentRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Read-tx assembly for the counsellor student detail (separate bean → proxied tx). Builds the
 * profile, journey, computed-union timeline, signals summary, and previous outcomes from the
 * loaded signal graph. The decision + AI Brief are produced by their services beforehand
 * (outside any held tx) and passed in detached.
 */
@Component
public class StudentReadTx {

    private final StudentRepository students;
    private final ChatConversationRepository conversations;
    private final ChatMessageRepository messages;
    private final ObjectMapper mapper;

    public StudentReadTx(StudentRepository students, ChatConversationRepository conversations,
                         ChatMessageRepository messages, ObjectMapper mapper) {
        this.students = students;
        this.conversations = conversations;
        this.messages = messages;
        this.mapper = mapper;
    }

    @Transactional(readOnly = true)
    public StudentDetailResponse assemble(String studentId, Decision decision, AiBriefData brief) {
        Student s = students.findWithSignalsById(studentId)
                .orElseThrow(() -> ApiException.notFound("Student not found: " + studentId));

        StudentInsight profileInsight = s.getInsight();
        String degreeLevel = profileInsight != null ? profileInsight.getDegreeLevel() : null;
        String intake = profileInsight != null ? profileInsight.getIntake() : null;
        StudentProfileDto profile = new StudentProfileDto(
                s.getId(), s.getName(), s.getEmail(), s.getPhone(),
                s.getTargetCountry(), s.getTargetCourse(), degreeLevel, intake,
                s.getBudgetLpa(), s.getLeadQuality(),
                s.getCounsellor() != null ? s.getCounsellor().getId() : null,
                s.getCounsellor() != null ? s.getCounsellor().getName() : null);

        List<String> journey = s.getMilestones().stream()
                .sorted(Comparator.comparing(Milestone::getAt, Comparator.nullsLast(Comparator.naturalOrder())))
                .map(Milestone::getLabel)
                .toList();

        List<TimelineItem> timeline = timeline(s);
        JsonNode signalsSummary = signalsSummary(s.getInsight());

        DecisionResponse decisionResponse = decision == null ? null : DecisionMapper.toResponse(decision);
        AiBriefResponse briefResponse = DecisionMapper.toBriefResponse(studentId, brief,
                decision != null ? decision.getCreatedAt() : null);

        List<OutcomeDto> outcomes = s.getOutcomes().stream()
                .sorted(Comparator.comparing(Outcome::getAt, Comparator.nullsLast(Comparator.reverseOrder())))
                .map(o -> new OutcomeDto(o.getId(), o.getType(), o.getNote(), o.getAt()))
                .toList();

        return new StudentDetailResponse(profile, s.getStage(), journey, timeline, signalsSummary,
                decisionResponse, briefResponse, outcomes);
    }

    private List<TimelineItem> timeline(Student s) {
        List<TimelineItem> items = new ArrayList<>();
        for (Milestone m : s.getMilestones()) {
            items.add(new TimelineItem("MILESTONE", m.getLabel(), m.getAt()));
        }
        for (LikedCourse lc : s.getLikedCourses()) {
            String name = lc.getCourse() != null ? lc.getCourse().getName() : "a course";
            items.add(new TimelineItem("LIKE", "Liked " + name, lc.getAt()));
        }
        for (ShortlistCollege sc : s.getShortlist()) {
            String name = sc.getCourse() != null ? sc.getCourse().getName() : "a college";
            items.add(new TimelineItem(sc.isRemoved() ? "REMOVE" : "SHORTLIST",
                    (sc.isRemoved() ? "Removed " : "Shortlisted ") + name, sc.getAt()));
        }
        for (PaymentOrder p : s.getPayments()) {
            items.add(new TimelineItem("PAYMENT", "Paid " + p.getPurpose(), p.getAt()));
        }
        for (AppointmentEvent a : s.getAppointments()) {
            items.add(new TimelineItem("BOOKING", "Booked " + a.getType() + " session", a.getCreatedAt()));
        }
        conversations.findByStudentId(s.getId())
                .map(ChatConversation::getId)
                .map(messages::findByConversationIdOrderBySeqAsc)
                .ifPresent(list -> {
                    for (ChatMessage m : list) {
                        String who = "ASSISTANT".equalsIgnoreCase(m.getRole()) ? "Advisor" : "Student";
                        items.add(new TimelineItem("CHAT", who + ": " + truncate(m.getContent()), m.getAt()));
                    }
                });
        items.sort(Comparator.comparing(TimelineItem::at, Comparator.nullsLast(Comparator.naturalOrder())));
        return items;
    }

    private JsonNode signalsSummary(StudentInsight in) {
        ObjectNode n = mapper.createObjectNode();
        if (in == null) {
            return n;
        }
        n.put("scholarshipInterest", in.getScholarshipInterest());
        n.put("financialConcern", name(in.getFinancialConcern()));
        n.put("roiConcern", name(in.getRoiConcern()));
        n.put("visaConcern", name(in.getVisaConcern()));
        n.put("placementConcern", name(in.getPlacementConcern()));
        n.put("countryConcern", name(in.getCountryConcern()));
        n.put("courseFitConcern", name(in.getCourseFitConcern()));
        n.put("countryPreference", in.getCountryPreference());
        n.put("coursePreference", in.getCoursePreference());
        n.put("trustLevel", in.getTrustLevel());
        n.put("confidenceLevel", in.getConfidenceLevel());
        n.put("engagementLevel", in.getEngagementLevel());
        n.put("conversationSummary", in.getConversationSummary());
        return n;
    }

    private static String name(Enum<?> e) {
        return e == null ? null : e.name();
    }

    private static String truncate(String s) {
        if (s == null) {
            return "";
        }
        return s.length() <= 80 ? s : s.substring(0, 77) + "...";
    }
}
