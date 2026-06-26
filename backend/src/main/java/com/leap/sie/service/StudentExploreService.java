package com.leap.sdi.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.leap.sdi.common.ApiException;
import com.leap.sdi.common.enums.ConcernLevel;
import com.leap.sdi.dto.request.ActionType;
import com.leap.sdi.dto.request.ExploreActionRequest;
import com.leap.sdi.dto.response.ExploreResponse;
import com.leap.sdi.dto.response.UniversityCardDto;
import com.leap.sdi.entity.Course;
import com.leap.sdi.entity.LikedCourse;
import com.leap.sdi.entity.ShortlistCollege;
import com.leap.sdi.entity.Student;
import com.leap.sdi.entity.StudentInsight;
import com.leap.sdi.entity.University;
import com.leap.sdi.repository.CourseRepository;
import com.leap.sdi.repository.StudentInsightRepository;
import com.leap.sdi.repository.StudentRepository;
import com.leap.sdi.repository.UniversityRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Student Explore (LLD §10): serve filtered universities and record exploration actions into
 * typed signal rows + {@code StudentInsight}. Performs a LIVE re-rank using the student's current
 * insight: budget filters/sorts, scholarship interest highlights scholarship-friendly options,
 * ROI/country concerns reorder — setting {@code highlighted} + {@code rankReason} on each card.
 */
@Service
public class StudentExploreService {

    private final StudentRepository students;
    private final UniversityRepository universities;
    private final CourseRepository courses;
    private final StudentInsightRepository insights;
    private final ObjectMapper mapper;

    public StudentExploreService(StudentRepository students, UniversityRepository universities,
                                 CourseRepository courses, StudentInsightRepository insights,
                                 ObjectMapper mapper) {
        this.students = students;
        this.universities = universities;
        this.courses = courses;
        this.insights = insights;
        this.mapper = mapper;
    }

    /** Build the explore page: filtered + live-reranked listing, plus shortlist + compare tray. */
    @Transactional(readOnly = true)
    public ExploreResponse explore(String studentId, String country, Double budget, String course,
                                   String degree, String intake) {
        Student student = students.findWithSignalsById(studentId)
                .orElseThrow(() -> ApiException.notFound("Student not found: " + studentId));
        StudentInsight insight = student.getInsight();

        // Filter inputs: explicit query params win, else fall back to the student's insight.
        String effCountry = firstNonBlank(country, insight != null ? insight.getSelectedCountry() : null);
        Double effBudget = budget != null ? budget : (insight != null ? insight.getBudgetLpa() : null);
        String effCourse = firstNonBlank(course, insight != null ? insight.getPreferredCourse() : null);
        String effDegree = firstNonBlank(degree, insight != null ? insight.getDegreeLevel() : null);

        Set<String> likedCourseIds = student.getLikedCourses().stream()
                .map(lc -> lc.getCourse() != null ? lc.getCourse().getId() : null)
                .filter(java.util.Objects::nonNull).collect(Collectors.toSet());
        Set<String> shortlistedCourseIds = student.getShortlist().stream()
                .filter(sc -> !sc.isRemoved())
                .map(sc -> sc.getCourse() != null ? sc.getCourse().getId() : null)
                .filter(java.util.Objects::nonNull).collect(Collectors.toSet());

        List<Course> allCourses = courses.findAll();

        List<UniversityCardDto> listing = allCourses.stream()
                .filter(c -> c.getUniversity() != null)
                .filter(c -> effCountry == null || effCountry.equalsIgnoreCase(c.getUniversity().getCountry()))
                .filter(c -> effDegree == null || effDegree.equalsIgnoreCase(c.getDegreeLevel()))
                .filter(c -> effCourse == null || matchesCourse(c, effCourse))
                .filter(c -> effBudget == null || c.getTuitionLpa() == null || c.getTuitionLpa() <= effBudget * 1.15)
                .map(c -> toCard(c, likedCourseIds, shortlistedCourseIds))
                .collect(Collectors.toCollection(ArrayList::new));

        reRank(listing, insight, effBudget);

        // Shortlist + compare-tray cards.
        List<UniversityCardDto> shortlistCards = student.getShortlist().stream()
                .filter(sc -> !sc.isRemoved() && sc.getCourse() != null)
                .map(sc -> toCard(sc.getCourse(), likedCourseIds, shortlistedCourseIds))
                .collect(Collectors.toList());

        List<String> comparedUniIds = insight != null && insight.getUniversitiesCompared() != null
                ? insight.getUniversitiesCompared() : List.of();
        List<UniversityCardDto> compareTray = listing.stream()
                .filter(card -> card.university() != null && comparedUniIds.contains(card.university().id()))
                .map(card -> withCompareTray(card, true))
                .collect(Collectors.toList());

        return new ExploreResponse(filtersNode(effCountry, effBudget, effCourse, effDegree, intake),
                listing, shortlistCards, compareTray);
    }

    /**
     * LIVE re-rank using the conversation/exploration signals (sets highlighted + rankReason):
     * budget → sort affordable first; scholarship interest → highlight scholarship-friendly
     * (lower-fee) options; ROI concern → reorder toward higher-ranked/value; country preference →
     * pull the preferred country to the top.
     */
    private void reRank(List<UniversityCardDto> cards, StudentInsight insight, Double budget) {
        boolean scholarship = insight != null && Boolean.TRUE.equals(insight.getScholarshipInterest());
        boolean roiConcern = insight != null && strong(insight.getRoiConcern());
        String prefCountry = insight != null ? firstNonBlank(insight.getCountryPreference(),
                insight.getSelectedCountry()) : null;

        for (int i = 0; i < cards.size(); i++) {
            UniversityCardDto c = cards.get(i);
            Double tuition = tuition(c);
            Integer ranking = ranking(c);
            String country = country(c);
            boolean highlighted = false;
            String reason = null;

            if (scholarship && tuition != null && (budget == null || tuition <= budget)) {
                highlighted = true;
                reason = "Strong scholarship/affordability fit for your stated interest.";
            } else if (roiConcern && ranking != null && ranking <= 60) {
                highlighted = true;
                reason = "High-ROI option — strong ranking and outcomes for your concern.";
            } else if (prefCountry != null && prefCountry.equalsIgnoreCase(country)) {
                highlighted = true;
                reason = "Matches your preferred destination: " + country + ".";
            } else if (budget != null && tuition != null && tuition <= budget) {
                reason = "Within your budget.";
            }

            cards.set(i, new UniversityCardDto(c.id(), c.university(), c.course(), highlighted, reason,
                    c.liked(), c.shortlisted(), c.inCompareTray(), c.matchScore()));
        }

        // Order: highlighted first; then preferred country; then by ranking; then by affordability.
        cards.sort(Comparator
                .comparing((UniversityCardDto c) -> !c.highlighted())
                .thenComparing(c -> prefCountry != null && prefCountry.equalsIgnoreCase(country(c)) ? 0 : 1)
                .thenComparing(c -> ranking(c) == null ? Integer.MAX_VALUE : ranking(c))
                .thenComparing(c -> tuition(c) == null ? Double.MAX_VALUE : tuition(c)));
    }

    private static Double tuition(UniversityCardDto c) {
        return c.course() != null ? c.course().tuitionPerYear() : null;
    }

    private static Integer ranking(UniversityCardDto c) {
        return c.university() != null ? c.university().ranking() : null;
    }

    private static String country(UniversityCardDto c) {
        return c.university() != null ? c.university().country() : null;
    }

    private static UniversityCardDto withCompareTray(UniversityCardDto c, boolean inTray) {
        return new UniversityCardDto(c.id(), c.university(), c.course(), c.highlighted(), c.rankReason(),
                c.liked(), c.shortlisted(), inTray, c.matchScore());
    }

    /** Record an explore action → typed signal row(s) + update the insight's exploration fields. */
    @Transactional
    public void action(String studentId, ExploreActionRequest req) {
        Student student = students.findWithSignalsById(studentId)
                .orElseThrow(() -> ApiException.notFound("Student not found: " + studentId));
        StudentInsight insight = ensureInsight(student);
        JsonNode payload = req.payload();

        switch (req.type()) {
            case VIEW -> addUnique(insight::getUniversitiesViewed, insight::setUniversitiesViewed,
                    text(payload, "universityId"));
            case COMPARE -> handleCompare(insight, payload);
            case REMOVE -> handleRemove(student, insight, text(payload, "courseId"), text(payload, "universityId"));
            case LIKE -> handleLike(student, text(payload, "courseId"));
            case SHORTLIST -> handleShortlist(student, text(payload, "courseId"));
            case FILTER -> applyFilter(insight, payload);
        }
        insight.setUpdatedAt(Instant.now());
        insights.save(insight);
        students.save(student);
    }

    // --- action handlers ---

    private void handleLike(Student student, String courseId) {
        Course course = requireCourse(courseId);
        LikedCourse lc = new LikedCourse();
        lc.setStudent(student);
        lc.setCourse(course);
        lc.setAt(Instant.now());
        student.getLikedCourses().add(lc);
    }

    private void handleShortlist(Student student, String courseId) {
        Course course = requireCourse(courseId);
        // Re-activate if previously removed, else add fresh.
        ShortlistCollege existing = student.getShortlist().stream()
                .filter(sc -> sc.getCourse() != null && courseId.equals(sc.getCourse().getId()))
                .findFirst().orElse(null);
        if (existing != null) {
            existing.setRemoved(false);
            existing.setAt(Instant.now());
        } else {
            ShortlistCollege sc = new ShortlistCollege();
            sc.setStudent(student);
            sc.setCourse(course);
            sc.setRemoved(false);
            sc.setAt(Instant.now());
            student.getShortlist().add(sc);
        }
    }

    /**
     * Toggle a university in/out of the compare tray. The client sends {@code inTray} as the DESIRED
     * next state, so {@code true} adds and {@code false} removes — fixing the prior behaviour where
     * removing (and "clear") never persisted because the handler only ever added.
     */
    private void handleCompare(StudentInsight insight, JsonNode payload) {
        String universityId = text(payload, "universityId");
        if (universityId == null) {
            return;
        }
        boolean inTray = payload != null && payload.hasNonNull("inTray") && payload.get("inTray").asBoolean();
        if (inTray) {
            addUnique(insight::getUniversitiesCompared, insight::setUniversitiesCompared, universityId);
        } else {
            removeFromList(insight::getUniversitiesCompared, insight::setUniversitiesCompared, universityId);
        }
    }

    private void handleRemove(Student student, StudentInsight insight, String courseId, String universityId) {
        if (courseId != null) {
            student.getShortlist().stream()
                    .filter(sc -> sc.getCourse() != null && courseId.equals(sc.getCourse().getId()))
                    .forEach(sc -> {
                        sc.setRemoved(true);
                        sc.setAt(Instant.now());
                    });
        }
        if (universityId != null) {
            addUnique(insight::getUniversitiesRemoved, insight::setUniversitiesRemoved, universityId);
        }
    }

    private void applyFilter(StudentInsight insight, JsonNode payload) {
        if (payload == null) {
            return;
        }
        if (payload.hasNonNull("country")) {
            insight.setSelectedCountry(payload.get("country").asText());
        }
        if (payload.hasNonNull("budget")) {
            insight.setBudgetLpa(payload.get("budget").asDouble());
        }
        if (payload.hasNonNull("course")) {
            insight.setPreferredCourse(payload.get("course").asText());
        }
        if (payload.hasNonNull("degree")) {
            insight.setDegreeLevel(payload.get("degree").asText());
        }
        if (payload.hasNonNull("intake")) {
            insight.setIntake(payload.get("intake").asText());
        }
        // Record the filter as an applied-filter signal line.
        List<String> applied = insight.getFiltersApplied() == null ? new ArrayList<>()
                : new ArrayList<>(insight.getFiltersApplied());
        applied.add(payload.toString());
        insight.setFiltersApplied(applied);
    }

    // --- helpers ---

    private StudentInsight ensureInsight(Student student) {
        if (student.getInsight() != null) {
            return student.getInsight();
        }
        StudentInsight in = new StudentInsight();
        in.setStudent(student);
        student.setInsight(in);
        return in;
    }

    private Course requireCourse(String courseId) {
        if (courseId == null) {
            throw ApiException.badRequest("courseId is required for this action");
        }
        return courses.findById(courseId)
                .orElseThrow(() -> ApiException.notFound("Course not found: " + courseId));
    }

    private UniversityCardDto toCard(Course c, Set<String> likedCourseIds, Set<String> shortlistedCourseIds) {
        University u = c.getUniversity();
        UniversityCardDto.UniversityRef university = new UniversityCardDto.UniversityRef(
                u.getId(), u.getName(), u.getCountry(), u.getCity(), u.getRanking(), null);
        UniversityCardDto.CourseRef course = new UniversityCardDto.CourseRef(
                c.getId(), u.getId(), c.getName(), c.getDegreeLevel(), c.getTuitionLpa(),
                null, null, null);
        return new UniversityCardDto(
                u.getId(), university, course, false, null,
                likedCourseIds.contains(c.getId()), shortlistedCourseIds.contains(c.getId()),
                false, null);
    }

    private static boolean matchesCourse(Course c, String q) {
        String ql = q.toLowerCase();
        return (c.getName() != null && c.getName().toLowerCase().contains(ql))
                || (c.getDiscipline() != null && c.getDiscipline().toLowerCase().contains(ql));
    }

    private static boolean strong(ConcernLevel l) {
        return l == ConcernLevel.HIGH || l == ConcernLevel.MEDIUM;
    }

    private static String firstNonBlank(String a, String b) {
        if (a != null && !a.isBlank()) {
            return a;
        }
        return b != null && !b.isBlank() ? b : null;
    }

    private static String text(JsonNode node, String field) {
        return node != null && node.hasNonNull(field) ? node.get(field).asText() : null;
    }

    private void addUnique(java.util.function.Supplier<List<String>> getter,
                           java.util.function.Consumer<List<String>> setter, String value) {
        if (value == null) {
            return;
        }
        Set<String> set = new LinkedHashSet<>(getter.get() == null ? List.of() : getter.get());
        set.add(value);
        setter.accept(new ArrayList<>(set));
    }

    private void removeFromList(java.util.function.Supplier<List<String>> getter,
                                java.util.function.Consumer<List<String>> setter, String value) {
        if (value == null) {
            return;
        }
        List<String> current = getter.get();
        if (current == null || current.isEmpty()) {
            return;
        }
        List<String> next = new ArrayList<>(current);
        next.remove(value);
        setter.accept(next);
    }

    private JsonNode filtersNode(String country, Double budget, String course, String degree, String intake) {
        ObjectNode n = mapper.createObjectNode();
        n.put("country", country);
        if (budget != null) {
            n.put("budget", budget);
        }
        n.put("course", course);
        n.put("degree", degree);
        n.put("intake", intake);
        return n;
    }

    /** Convenience for callers that pass a raw filter map. */
    public ExploreResponse explore(String studentId, Map<String, String> filters) {
        return explore(studentId,
                filters.get("country"),
                filters.containsKey("budget") ? Double.valueOf(filters.get("budget")) : null,
                filters.get("course"), filters.get("degree"), filters.get("intake"));
    }
}
