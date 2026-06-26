package com.leap.sdi.llm;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.leap.sdi.common.ApiException;
import com.leap.sdi.dto.engine.AlternativeUni;
import com.leap.sdi.dto.engine.DecisionContext;
import com.leap.sdi.dto.engine.DeterministicDecision;
import com.leap.sdi.dto.engine.ExpectationGap;
import com.leap.sdi.dto.engine.ProductOpportunity;
import com.leap.sdi.dto.llm.StudentProfile;
import com.leap.sdi.entity.ChatMessage;
import com.leap.sdi.entity.StudentInsight;
import com.leap.sdi.entity.University;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import org.springframework.util.StreamUtils;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Loads the three frozen system prompts (cacheable) from {@code resources/prompts/} and assembles
 * the per-task user payload as a compact JSON string (LLD §13). The prompts are loaded once at
 * construction (frozen → cache-safe, no timestamps/IDs in them).
 */
@Component
public class PromptBuilder {

    private final ObjectMapper mapper;
    private final String advisorSystem;
    private final String decisionSystem;
    private final String aiBriefSystem;

    public PromptBuilder(ObjectMapper mapper) {
        this.mapper = mapper;
        this.advisorSystem = load("prompts/advisor.txt");
        this.decisionSystem = load("prompts/decision.txt");
        this.aiBriefSystem = load("prompts/ai-brief.txt");
    }

    private static String load(String path) {
        try {
            return StreamUtils.copyToString(new ClassPathResource(path).getInputStream(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to load frozen prompt: " + path, e);
        }
    }

    public String advisorSystem() {
        return advisorSystem;
    }

    public String decisionSystem() {
        return decisionSystem;
    }

    public String aiBriefSystem() {
        return aiBriefSystem;
    }

    private String write(Object node) {
        try {
            return mapper.writeValueAsString(node);
        } catch (JsonProcessingException e) {
            throw new ApiException(org.springframework.http.HttpStatus.INTERNAL_SERVER_ERROR,
                    "Failed to serialise Claude payload", e);
        }
    }

    /** Advisor user payload: profile/insight context + relevant catalog + the new user message. */
    public String advisorUserPayload(StudentInsight insight, List<University> context,
                                     List<String> shortlistedCourses, List<ChatMessage> history,
                                     String userText) {
        ObjectNode root = mapper.createObjectNode();
        root.set("studentInsight", insightNode(insight));

        // DEMO-MODE intelligence extension: the profile built so far + which high-value fields are
        // still unknown, so the advisor can ask for at most ONE missing one when natural.
        // Deterministic keyword extraction from conversation history enriches the stored profile
        // before the AI sees it, reducing spurious re-asks for already-shared information.
        StudentProfile profile = insight == null ? null : insight.getProfile();
        StudentProfile historyProfile = extractProfileFromHistory(history);
        StudentProfile enrichedProfile = StudentProfile.merge(profile, historyProfile);
        root.set("profileSoFar", profileNode(enrichedProfile));
        ArrayNode missing = root.putArray("missingProfileFields");
        for (String label : missingProfileLabels(enrichedProfile)) {
            missing.add(label);
        }
        root.put("knownProfileSummary", buildKnownProfileSummary(enrichedProfile));

        // Courses the student has already shortlisted / liked — the advisor MUST know these.
        ArrayNode shortlist = root.putArray("studentShortlistedCourses");
        if (shortlistedCourses != null) {
            for (String label : shortlistedCourses) {
                shortlist.add(label);
            }
        }

        ArrayNode unis = root.putArray("relevantUniversities");
        if (context != null) {
            for (University u : context) {
                ObjectNode n = unis.addObject();
                n.put("name", u.getName());
                n.put("country", u.getCountry());
                n.put("city", u.getCity());
                if (u.getRanking() != null) {
                    n.put("ranking", u.getRanking());
                }
                if (u.getTuitionLpa() != null) {
                    n.put("tuitionLpa", u.getTuitionLpa());
                }
                if (u.getRequiredExam() != null) {
                    n.put("requiredExam", u.getRequiredExam());
                }
                if (u.getMinScore() != null) {
                    n.put("minScore", u.getMinScore());
                }
            }
        }
        root.put("userMessage", userText == null ? "" : userText);
        return write(root);
    }

    /** Decision user payload: the engine's deterministic output + the context signals. */
    public String decisionUserPayload(DecisionContext ctx, DeterministicDecision det) {
        ObjectNode root = mapper.createObjectNode();

        ObjectNode engine = root.putObject("engineOutput");
        engine.put("readiness", det.readiness());
        engine.put("band", det.band() == null ? null : det.band().name());
        engine.put("candidateBlocker", det.candidateBlocker() == null ? null : det.candidateBlocker().name());
        engine.put("blockerEvidence", det.blockerEvidence());
        engine.put("candidateOwner", det.candidateOwner() == null ? null : det.candidateOwner().name());
        engine.put("candidateChannel", det.candidateChannel() == null ? null : det.candidateChannel().name());
        ArrayNode contribs = engine.putArray("contributions");
        if (det.contributions() != null) {
            det.contributions().forEach(c -> {
                ObjectNode cn = contribs.addObject();
                cn.put("signal", c.signal());
                cn.put("points", c.points());
            });
        }

        ObjectNode profile = root.putObject("student");
        profile.put("stage", ctx.stage() == null ? null : ctx.stage().name());
        profile.put("shortlistCount", ctx.shortlistCount());
        profile.put("likedCount", ctx.likedCount());
        profile.put("removedCount", ctx.removedCount());
        profile.put("documentsCount", ctx.documentsCount());
        profile.put("paymentsCount", ctx.paymentsCount());
        profile.put("hasFinancing", ctx.hasFinancing());
        profile.put("hasBooking", ctx.hasBooking());
        profile.put("attendedAppointment", ctx.attendedAppointment());

        root.set("conversationSignals", insightNode(ctx.insight()));

        ArrayNode outcomes = root.putArray("previousOutcomes");
        if (ctx.previousOutcomes() != null) {
            ctx.previousOutcomes().forEach(o -> {
                ObjectNode on = outcomes.addObject();
                on.put("type", o.getType() == null ? null : o.getType().name());
                on.put("note", o.getNote());
            });
        }
        return write(root);
    }

    /** AI Brief user payload: the transcript + insight + the decision. */
    public String aiBriefUserPayload(MeetingContext ctx) {
        ObjectNode root = mapper.createObjectNode();

        if (ctx.student() != null) {
            ObjectNode s = root.putObject("student");
            s.put("name", ctx.student().getName());
            s.put("targetCountry", ctx.student().getTargetCountry());
            s.put("targetCourse", ctx.student().getTargetCourse());
            s.put("budgetLpa", ctx.student().getBudgetLpa());
            s.put("stage", ctx.student().getStage() == null ? null : ctx.student().getStage().name());
        }

        ArrayNode transcript = root.putArray("conversation");
        if (ctx.history() != null) {
            ctx.history().forEach(m -> {
                ObjectNode mn = transcript.addObject();
                mn.put("role", m.getRole());
                mn.put("content", m.getContent());
            });
        }

        root.set("conversationSignals", insightNode(ctx.insight()));

        if (ctx.reasoning() != null) {
            ObjectNode d = root.putObject("decision");
            if (ctx.deterministic() != null) {
                d.put("readiness", ctx.deterministic().readiness());
                d.put("band", ctx.deterministic().band() == null ? null : ctx.deterministic().band().name());
            }
            d.put("primaryBlocker", ctx.reasoning().primaryBlocker() == null
                    ? null : ctx.reasoning().primaryBlocker().name());
            d.put("recommendedOwner", ctx.reasoning().recommendedOwner() == null
                    ? null : ctx.reasoning().recommendedOwner().name());
            d.put("recommendedChannel", ctx.reasoning().recommendedChannel() == null
                    ? null : ctx.reasoning().recommendedChannel().name());
            d.put("nextBestAction", ctx.reasoning().nextBestAction());
        }

        // DEMO-MODE intelligence extension: the DETERMINISTIC engine inputs Claude must weave in
        // (profile, expectation gap, opportunities, counsellor-only alternatives). Engine owns the
        // facts; Claude composes the snapshot + prose around them.
        root.set("profile", profileNode(ctx.profile()));
        root.set("expectationGap", gapNode(ctx.expectationGap()));
        root.set("opportunities", opportunitiesNode(ctx.opportunities()));
        root.set("alternativeUniversities", alternativesNode(ctx.alternativeUniversities()));
        return write(root);
    }

    /** Serialise the {@link StudentProfile} (all nullable; null = "Unknown"). */
    private com.fasterxml.jackson.databind.JsonNode profileNode(StudentProfile p) {
        if (p == null) {
            return mapper.nullNode();
        }
        ObjectNode n = mapper.createObjectNode();
        n.put("graduationYear", p.graduationYear());
        n.put("degree", p.degree());
        n.put("percentageOrCgpa", p.percentageOrCgpa());
        n.put("backlogs", p.backlogs());
        n.put("educationGapYears", p.educationGapYears());
        n.put("budgetLpa", p.budgetLpa());
        n.put("countryPreference", p.countryPreference());
        n.put("preferredCourse", p.preferredCourse());
        n.put("intake", p.intake());
        n.put("careerGoal", p.careerGoal());
        n.put("motivation", p.motivation());
        n.put("englishTest", p.englishTest());
        n.put("englishTestScore", p.englishTestScore());
        n.put("flexibility", p.flexibility());
        n.put("dreamUniversity", p.dreamUniversity());
        return n;
    }

    private com.fasterxml.jackson.databind.JsonNode gapNode(ExpectationGap g) {
        if (g == null) {
            return mapper.nullNode();
        }
        ObjectNode n = mapper.createObjectNode();
        n.put("level", g.level() == null ? null : g.level().name());
        n.put("explanation", g.explanation());
        return n;
    }

    private ArrayNode opportunitiesNode(List<ProductOpportunity> opps) {
        ArrayNode arr = mapper.createArrayNode();
        if (opps != null) {
            for (ProductOpportunity o : opps) {
                ObjectNode n = arr.addObject();
                n.put("type", o.type() == null ? null : o.type().name());
                n.put("title", o.title());
                n.put("reason", o.reason());
                n.put("productUrl", o.productUrl());
                n.put("relevance", o.relevance());
            }
        }
        return arr;
    }

    private ArrayNode alternativesNode(List<AlternativeUni> alts) {
        ArrayNode arr = mapper.createArrayNode();
        if (alts != null) {
            for (AlternativeUni a : alts) {
                ObjectNode n = arr.addObject();
                n.put("name", a.name());
                n.put("country", a.country());
                n.put("course", a.course());
                n.put("reason", a.reason());
                n.put("profileFit", a.profileFit());
                n.put("admitChance", a.admitChance());
                n.put("budgetMatch", a.budgetMatch());
                if (a.tuitionLpa() != null) n.put("tuitionLpa", a.tuitionLpa());
                if (a.scholarshipAvailable() != null) n.put("scholarshipAvailable", a.scholarshipAvailable());
                if (a.backlogCompatible() != null) n.put("backlogCompatible", a.backlogCompatible());
                if (a.englishTestCompatible() != null) n.put("englishTestCompatible", a.englishTestCompatible());
                n.put("roi", a.roi());
                n.put("placementQuality", a.placementQuality());
                n.put("counsellorRecommendation", a.counsellorRecommendation());
            }
        }
        return arr;
    }

    /**
     * Deterministic keyword/regex extraction over the USER-side conversation history.
     * Scans all USER messages concatenated together, returning a {@link StudentProfile} with only
     * the fields that were positively detected (all others null). Merging this with the stored
     * profile prevents the AI from re-asking for information the student already shared.
     */
    private static StudentProfile extractProfileFromHistory(List<ChatMessage> history) {
        if (history == null || history.isEmpty()) {
            return null;
        }

        // Collect all USER message text into a single lower-cased blob for pattern matching.
        StringBuilder sb = new StringBuilder();
        for (ChatMessage m : history) {
            if ("USER".equalsIgnoreCase(m.getRole()) && m.getContent() != null) {
                sb.append(m.getContent()).append(" ");
            }
        }
        String text = sb.toString();
        String lower = text.toLowerCase(java.util.Locale.ROOT);

        // -- Budget --
        Integer budgetLpa = null;
        Pattern budgetPattern = Pattern.compile("(\\d+)\\s*(?:lakh|lpa|l\\b)", Pattern.CASE_INSENSITIVE);
        Matcher budgetMatcher = budgetPattern.matcher(text);
        if (budgetMatcher.find()) {
            try {
                budgetLpa = Integer.parseInt(budgetMatcher.group(1));
            } catch (NumberFormatException ignored) { }
        }

        // -- CGPA --
        String percentageOrCgpa = null;
        Pattern cgpaPattern = Pattern.compile("(\\d+\\.?\\d*)\\s*(?:cgpa|gpa)", Pattern.CASE_INSENSITIVE);
        Matcher cgpaMatcher = cgpaPattern.matcher(text);
        if (cgpaMatcher.find()) {
            percentageOrCgpa = cgpaMatcher.group(1) + " CGPA";
        } else {
            // Try "cgpa is X" / "cgpa of X" ordering
            Pattern cgpaAltPattern = Pattern.compile("(?:cgpa|gpa)\\s*(?:is|of|:)?\\s*(\\d+\\.?\\d*)", Pattern.CASE_INSENSITIVE);
            Matcher cgpaAltMatcher = cgpaAltPattern.matcher(text);
            if (cgpaAltMatcher.find()) {
                percentageOrCgpa = cgpaAltMatcher.group(1) + " CGPA";
            }
        }

        // -- Percentage (only if CGPA not already found) --
        if (percentageOrCgpa == null) {
            Pattern pctPattern = Pattern.compile("(\\d+)\\s*%");
            Matcher pctMatcher = pctPattern.matcher(text);
            if (pctMatcher.find()) {
                percentageOrCgpa = pctMatcher.group(1) + "%";
            }
        }

        // -- Country preference --
        String countryPreference = null;
        if (lower.contains("canada")) countryPreference = "Canada";
        else if (lower.contains("united kingdom") || lower.contains("uk")) countryPreference = "UK";
        else if (lower.contains("united states") || lower.contains("usa")) countryPreference = "USA";
        else if (lower.contains("australia")) countryPreference = "Australia";
        else if (lower.contains("ireland")) countryPreference = "Ireland";
        else if (lower.contains("germany")) countryPreference = "Germany";
        else if (lower.contains("new zealand")) countryPreference = "New Zealand";
        else if (lower.contains("singapore")) countryPreference = "Singapore";

        // -- English test --
        String englishTest = null;
        if (lower.contains("no ielts") || lower.contains("not taken") || lower.contains("haven't taken") || lower.contains("no test")) {
            englishTest = "NONE";
        } else if (lower.contains("ielts")) {
            englishTest = "IELTS";
        } else if (lower.contains("pte")) {
            englishTest = "PTE";
        } else if (lower.contains("det")) {
            englishTest = "DET";
        }

        // -- Backlogs --
        Integer backlogs = null;
        if (lower.contains("no backlog") || lower.contains("zero backlog") || lower.contains("0 backlog")) {
            backlogs = 0;
        } else {
            Pattern backlogPattern = Pattern.compile("(\\d+)\\s*backlog", Pattern.CASE_INSENSITIVE);
            Matcher backlogMatcher = backlogPattern.matcher(text);
            if (backlogMatcher.find()) {
                try {
                    backlogs = Integer.parseInt(backlogMatcher.group(1));
                } catch (NumberFormatException ignored) { }
            }
        }

        // -- Preferred course --
        String preferredCourse = null;
        if (lower.contains("artificial intelligence") || lower.contains(" ai ") || lower.endsWith(" ai")) {
            preferredCourse = "Artificial Intelligence";
        } else if (lower.contains("machine learning") || lower.contains(" ml ") || lower.endsWith(" ml")) {
            preferredCourse = "Machine Learning";
        } else if (lower.contains("data science")) {
            preferredCourse = "Data Science";
        } else if (lower.contains("computer science") || lower.contains(" cs ") || lower.endsWith(" cs")) {
            preferredCourse = "Computer Science";
        } else if (lower.contains("mba")) {
            preferredCourse = "MBA";
        } else if (lower.contains("finance")) {
            preferredCourse = "Finance";
        } else if (lower.contains("marketing")) {
            preferredCourse = "Marketing";
        }

        // -- Intake --
        String intake = null;
        Pattern fallPattern = Pattern.compile("fall\\s*(\\d{4})", Pattern.CASE_INSENSITIVE);
        Matcher fallMatcher = fallPattern.matcher(text);
        if (fallMatcher.find()) {
            intake = "Fall " + fallMatcher.group(1);
        } else {
            Pattern springPattern = Pattern.compile("spring\\s*(\\d{4})", Pattern.CASE_INSENSITIVE);
            Matcher springMatcher = springPattern.matcher(text);
            if (springMatcher.find()) {
                intake = "Spring " + springMatcher.group(1);
            } else if (lower.contains("january") || lower.contains("jan")) {
                Pattern yearPattern = Pattern.compile("\\b(20\\d{2})\\b");
                Matcher yearMatcher = yearPattern.matcher(text);
                if (yearMatcher.find()) {
                    intake = "Winter " + yearMatcher.group(1);
                }
            } else if (lower.contains("september") || lower.contains("sep")) {
                Pattern yearPattern = Pattern.compile("\\b(20\\d{2})\\b");
                Matcher yearMatcher = yearPattern.matcher(text);
                if (yearMatcher.find()) {
                    intake = "Fall " + yearMatcher.group(1);
                }
            }
        }

        // If nothing was detected, return null so the merge is a no-op.
        if (budgetLpa == null && percentageOrCgpa == null && countryPreference == null
                && englishTest == null && backlogs == null && preferredCourse == null && intake == null) {
            return null;
        }

        return new StudentProfile(
                null,             // graduationYear — not detectable via simple patterns
                null,             // degree — not detectable via simple patterns
                percentageOrCgpa,
                backlogs,
                null,             // educationGapYears — not detectable via simple patterns
                budgetLpa,
                countryPreference,
                preferredCourse,
                intake,
                null,             // careerGoal — not detectable via simple patterns
                null,             // motivation — not detectable via simple patterns
                englishTest,
                null,             // englishTestScore — requires score parsing not covered here
                null,             // flexibility — not detectable via simple patterns
                null              // dreamUniversity — not detectable via simple patterns
        );
    }

    /**
     * Builds a compact one-liner of known profile fields, e.g.
     * "Budget: ₹30L | CGPA: 8.9 | Course: AI | Country: Canada"
     * Only non-null/non-blank fields appear. Returns an empty string if nothing is known.
     */
    private static String buildKnownProfileSummary(StudentProfile p) {
        if (p == null) {
            return "";
        }
        List<String> parts = new java.util.ArrayList<>();
        if (p.budgetLpa() != null) parts.add("Budget: ₹" + p.budgetLpa() + "L");
        if (p.percentageOrCgpa() != null && !p.percentageOrCgpa().isBlank()) parts.add("Score: " + p.percentageOrCgpa());
        if (p.preferredCourse() != null && !p.preferredCourse().isBlank()) parts.add("Course: " + p.preferredCourse());
        if (p.countryPreference() != null && !p.countryPreference().isBlank()) parts.add("Country: " + p.countryPreference());
        if (p.englishTest() != null && !p.englishTest().isBlank() && !"UNKNOWN".equalsIgnoreCase(p.englishTest()))
            parts.add("English: " + p.englishTest());
        if (p.backlogs() != null) parts.add("Backlogs: " + p.backlogs());
        if (p.intake() != null && !p.intake().isBlank()) parts.add("Intake: " + p.intake());
        if (p.degree() != null && !p.degree().isBlank()) parts.add("Degree: " + p.degree());
        return String.join(" | ", parts);
    }

    /** Human labels of the still-unknown high-value profile fields (for the advisor's one-question rule). */
    public static List<String> missingProfileLabels(StudentProfile p) {
        List<String> out = new java.util.ArrayList<>();
        if (p == null) {
            // Nothing known yet — surface the highest-value fields first.
            out.add("Academic score (CGPA/%)");
            out.add("Budget");
            out.add("English test status");
            out.add("Preferred country");
            out.add("Preferred course");
            return out;
        }
        if (p.percentageOrCgpa() == null || p.percentageOrCgpa().isBlank()) out.add("Academic score (CGPA/%)");
        if (p.budgetLpa() == null) out.add("Budget");
        if (isUnknownExam(p.englishTest())) out.add("English test status");
        if (p.countryPreference() == null || p.countryPreference().isBlank()) out.add("Preferred country");
        if (p.preferredCourse() == null || p.preferredCourse().isBlank()) out.add("Preferred course");
        if (p.degree() == null || p.degree().isBlank()) out.add("Undergraduate degree");
        if (p.intake() == null || p.intake().isBlank()) out.add("Target intake");
        if (p.careerGoal() == null || p.careerGoal().isBlank()) out.add("Career goal");
        if (p.backlogs() == null) out.add("Backlogs");
        return out;
    }

    private static boolean isUnknownExam(String exam) {
        if (exam == null || exam.isBlank()) {
            return true;
        }
        String e = exam.trim().toUpperCase(java.util.Locale.ROOT);
        return "UNKNOWN".equals(e);
    }

    private ObjectNode insightNode(StudentInsight in) {
        ObjectNode n = mapper.createObjectNode();
        if (in == null) {
            return n;
        }
        n.put("selectedCountry", in.getSelectedCountry());
        n.put("budgetLpa", in.getBudgetLpa());
        n.put("preferredCourse", in.getPreferredCourse());
        n.put("degreeLevel", in.getDegreeLevel());
        n.put("intake", in.getIntake());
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
}
