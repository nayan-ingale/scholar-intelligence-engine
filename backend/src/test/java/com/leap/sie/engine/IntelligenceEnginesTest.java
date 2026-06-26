package com.leap.sie.engine;

import com.leap.sie.common.enums.MatchLevel;
import com.leap.sie.common.enums.OpportunityType;
import com.leap.sie.dto.engine.AlternativeUni;
import com.leap.sie.dto.engine.ExpectationGap;
import com.leap.sie.dto.engine.ProductOpportunity;
import com.leap.sie.dto.llm.StudentProfile;
import com.leap.sie.entity.University;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Credibility surface for the DEMO-MODE intelligence extension: the three pure engines
 * (OpportunityEngine, ExpectationGapEngine, AlternativeUniEngine) + the StudentProfile merge.
 * Deterministic — pins the v1 rules so the demo reads correctly.
 */
class IntelligenceEnginesTest {

    private final OpportunityEngine opportunities = new OpportunityEngine();
    private final ExpectationGapEngine expectation = new ExpectationGapEngine();
    private final AlternativeUniEngine alternatives = new AlternativeUniEngine();

    private static University uni(String name, String country, int ranking, double tuition,
                                  String exam, Integer minScore) {
        University u = new University();
        u.setName(name);
        u.setCountry(country);
        u.setRanking(ranking);
        u.setTuitionLpa(tuition);
        u.setRequiredExam(exam);
        u.setMinScore(minScore);
        return u;
    }

    /** All-null profile except the two named fields, to keep tests terse. */
    private static StudentProfile profile(Integer budgetLpa, String country, String exam,
                                          String examScore, Integer backlogs, String flexibility) {
        return new StudentProfile(null, null, null, backlogs, null, budgetLpa, country, null, null,
                null, null, exam, examScore, flexibility, null);
    }

    // --- OpportunityEngine -----------------------------------------------------------------

    @Test
    void ielts_prep_fires_when_shortlist_requires_ielts_and_student_has_no_test() {
        List<University> targets = List.of(
                uni("Stanford University", "USA", 3, 52, "IELTS", 7),
                uni("Carnegie Mellon University", "USA", 5, 48, "IELTS", 7));
        StudentProfile p = profile(45, "USA", "NONE", null, 0, null);

        List<ProductOpportunity> out = opportunities.match(p, targets);

        assertEquals(1, out.size());
        ProductOpportunity op = out.get(0);
        assertEquals(OpportunityType.IELTS_LIY, op.type());
        assertEquals(OpportunityEngine.IELTS_LIY_URL, op.productUrl());
        assertTrue(op.reason().contains("IELTS"), "reason names the required exam: " + op.reason());
    }

    @Test
    void no_opportunity_when_ielts_already_satisfied() {
        List<University> targets = List.of(uni("Stanford University", "USA", 3, 52, "IELTS", 7));
        StudentProfile p = profile(45, "USA", "IELTS", "7.5", 0, null);

        assertTrue(opportunities.match(p, targets).isEmpty(),
                "a satisfied IELTS score must not trigger prep");
    }

    @Test
    void ielts_prep_fires_when_score_below_bar() {
        List<University> targets = List.of(uni("Stanford University", "USA", 3, 52, "IELTS", 7));
        StudentProfile p = profile(45, "USA", "IELTS", "6.5", 0, null); // below 7

        List<ProductOpportunity> out = opportunities.match(p, targets);
        assertEquals(1, out.size());
        assertEquals(OpportunityType.IELTS_LIY, out.get(0).type());
    }

    @Test
    void pte_and_det_prep_route_correctly() {
        StudentProfile noTest = profile(30, "Canada", "NONE", null, 0, null);
        assertEquals(OpportunityType.PTE_LIY,
                opportunities.match(noTest, List.of(uni("UBC", "Canada", 14, 28, "PTE", 65))).get(0).type());
        assertEquals(OpportunityType.DET_PREP,
                opportunities.match(noTest, List.of(uni("Monash", "Australia", 22, 28, "DET", 115))).get(0).type());
    }

    @Test
    void no_opportunity_when_no_university_requires_an_exam() {
        List<University> targets = List.of(uni("Somewhere", "USA", 30, 20, null, null));
        assertTrue(opportunities.match(profile(40, "USA", "NONE", null, 0, null), targets).isEmpty());
        assertTrue(opportunities.match(null, targets).isEmpty(), "null profile → empty, never crashes");
        assertTrue(opportunities.match(profile(40, "USA", "NONE", null, 0, null), List.of()).isEmpty());
    }

    // --- ExpectationGapEngine --------------------------------------------------------------

    @Test
    void low_gap_when_budget_far_below_tuition() {
        // Budget 15 LPA vs cheapest tuition 48 LPA (well below 60%) + IELTS not taken → penalty ≥3 → LOW.
        List<University> targets = List.of(
                uni("Carnegie Mellon University", "USA", 5, 48, "IELTS", 7),
                uni("Stanford University", "USA", 3, 52, "IELTS", 7));
        StudentProfile p = profile(15, "USA", "NONE", null, 0, null);

        ExpectationGap gap = expectation.evaluate(p, targets);
        assertEquals(MatchLevel.LOW, gap.level(), gap.explanation());
    }

    @Test
    void high_gap_when_budget_covers_tuition_and_test_done() {
        List<University> targets = List.of(uni("UBC", "Canada", 14, 28, "PTE", 65));
        StudentProfile p = profile(30, "Canada", "PTE", "70", 0, null);

        ExpectationGap gap = expectation.evaluate(p, targets);
        assertEquals(MatchLevel.HIGH, gap.level(), gap.explanation());
    }

    @Test
    void medium_gap_when_only_test_missing() {
        List<University> targets = List.of(uni("UBC", "Canada", 14, 28, "PTE", 65));
        StudentProfile p = profile(30, "Canada", "NONE", null, 0, null); // budget fine, test missing

        ExpectationGap gap = expectation.evaluate(p, targets);
        assertEquals(MatchLevel.MEDIUM, gap.level(), gap.explanation());
    }

    // --- AlternativeUniEngine --------------------------------------------------------------

    @Test
    void alternatives_suggested_when_gap_is_low() {
        List<University> shortlisted = List.of(uni("Stanford University", "USA", 3, 52, "IELTS", 7));
        List<University> catalog = List.of(
                uni("Stanford University", "USA", 3, 52, "IELTS", 7),
                uni("Georgia Institute of Technology", "USA", 12, 38, "IELTS", 7),
                uni("University of Texas at Austin", "USA", 18, 34, "IELTS", 7));
        StudentProfile p = profile(35, "USA", "NONE", null, 0, null);
        ExpectationGap low = new ExpectationGap(MatchLevel.LOW, "unrealistic");

        List<AlternativeUni> out = alternatives.suggest(p, shortlisted, catalog, low);

        assertFalse(out.isEmpty(), "LOW gap must yield alternatives");
        assertTrue(out.size() <= 3);
        assertTrue(out.stream().noneMatch(a -> a.name().equals("Stanford University")),
                "must exclude the already-shortlisted university");
        out.forEach(a -> assertNotNull(a.reason()));
    }

    @Test
    void alternatives_suggested_when_flexible_even_at_high_gap() {
        List<University> shortlisted = List.of(uni("Stanford University", "USA", 3, 52, "IELTS", 7));
        List<University> catalog = List.of(
                uni("Stanford University", "USA", 3, 52, "IELTS", 7),
                uni("University of Texas at Austin", "USA", 18, 34, "IELTS", 7));
        StudentProfile flexible = profile(60, "USA", "IELTS", "7.5", 0, "Flexible and open on university");
        ExpectationGap high = new ExpectationGap(MatchLevel.HIGH, "aligned");

        assertFalse(alternatives.suggest(flexible, shortlisted, catalog, high).isEmpty(),
                "flexibility alone should surface alternatives");
    }

    @Test
    void no_alternatives_when_aligned_and_not_flexible() {
        List<University> catalog = List.of(uni("University of Texas at Austin", "USA", 18, 34, "IELTS", 7));
        StudentProfile p = profile(60, "USA", "IELTS", "7.5", 0, null);
        ExpectationGap high = new ExpectationGap(MatchLevel.HIGH, "aligned");

        assertTrue(alternatives.suggest(p, List.of(), catalog, high).isEmpty());
    }

    // --- StudentProfile.merge --------------------------------------------------------------

    @Test
    void merge_keeps_stored_when_incoming_field_is_null_or_blank() {
        StudentProfile stored = profile(45, "USA", "IELTS", "7.0", 0, null);
        StudentProfile incoming = new StudentProfile(null, null, "8.5 CGPA", null, null, null,
                "", null, null, null, null, null, null, null, null);

        StudentProfile merged = StudentProfile.merge(stored, incoming);

        assertEquals(45, merged.budgetLpa(), "null incoming keeps stored budget");
        assertEquals("USA", merged.countryPreference(), "blank incoming country keeps stored");
        assertEquals("IELTS", merged.englishTest());
        assertEquals("8.5 CGPA", merged.percentageOrCgpa(), "non-null incoming wins");
    }

    @Test
    void merge_handles_null_arguments() {
        StudentProfile p = profile(45, "USA", "IELTS", "7.0", 0, null);
        assertEquals(p, StudentProfile.merge(null, p));
        assertEquals(p, StudentProfile.merge(p, null));
        assertNull(StudentProfile.merge(null, null));
    }
}
