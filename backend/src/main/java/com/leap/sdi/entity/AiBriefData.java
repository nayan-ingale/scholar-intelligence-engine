package com.leap.sdi.entity;

import com.leap.sdi.dto.engine.AlternativeUni;
import com.leap.sdi.dto.engine.ExpectationGap;
import com.leap.sdi.dto.engine.ProductOpportunity;
import com.leap.sdi.dto.llm.StudentProfile;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

/**
 * The "AI Brief" payload persisted as a JSON column on {@link Decision} (NOT a separate
 * entity — LLD/CHANGELOG: "AI Brief" supersedes "MeetingPrep"). Mutable POJO so Hibernate's
 * {@code @JdbcTypeCode(SqlTypes.JSON)} + Jackson can (de)serialise it.
 *
 * <p>Mirrors the {@code dto/llm/AiBrief} record shape (the live Claude {@code prepareMeeting}
 * output) — the counsellor briefing: summary, goals, concerns, behaviour, questions already
 * asked, recommended opening, things not to repeat, talking points, next best action.
 *
 * <p>DEMO-MODE intelligence extension (additive): also persists the {@code studentSnapshot},
 * {@code profile}, {@code expectationGap}, {@code alternativeUniversities}, and
 * {@code opportunities}. Nested records are immutable but Jackson (de)serialises them fine inside
 * the JSON column.
 */
@Getter
@Setter
@NoArgsConstructor
public class AiBriefData {

    private String summary;
    private List<String> goals = new ArrayList<>();
    private List<String> mainConcerns = new ArrayList<>();
    private String behaviourSummary;
    private List<String> questionsAlreadyAsked = new ArrayList<>();
    private String recommendedOpening;
    private List<String> thingsNotToRepeat = new ArrayList<>();
    private List<String> talkingPoints = new ArrayList<>();
    private String nextBestAction;

    // --- DEMO-MODE intelligence extension (additive) ---
    private String studentSnapshot;
    private StudentProfile profile;
    private ExpectationGap expectationGap;
    private List<AlternativeUni> alternativeUniversities = new ArrayList<>();
    private List<ProductOpportunity> opportunities = new ArrayList<>();
}
