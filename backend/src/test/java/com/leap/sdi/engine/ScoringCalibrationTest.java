package com.leap.sdi.engine;

import com.leap.sdi.common.enums.ConcernLevel;
import com.leap.sdi.common.enums.Stage;
import com.leap.sdi.dto.engine.DecisionContext;
import com.leap.sdi.dto.llm.StudentProfile;
import com.leap.sdi.entity.StudentInsight;
import com.leap.sdi.entity.University;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * PURE calibration suite (no Spring context) for the deterministic scorers. Each scorer is
 * instantiated directly and fed hand-built {@link DecisionContext} / {@link StudentInsight} /
 * {@link University} objects. Assertions pin EXACT score RANGES derived from the pinned weight
 * tables, plus the critical STABILITY guarantees (determinism + dimension isolation).
 *
 * <p>The Golden Rule under test: the engine owns every number, deterministically and repeatably.
 */
class ScoringCalibrationTest {

    private final InterestScorer interestScorer = new InterestScorer();
    private final TrustScorer trustScorer = new TrustScorer();
    private final ProfileFitScorer profileFitScorer = new ProfileFitScorer();
    private final ConfidenceCalculator confidenceCalculator = new ConfidenceCalculator();
    private final ConcernSeverityDeriver concernSeverityDeriver = new ConcernSeverityDeriver();

    // ─────────────────────────────────────────────────────────────────────────
    // Builders
    // ─────────────────────────────────────────────────────────────────────────

    /** Empty insight (all null/absent) — the cold-start baseline. */
    private static StudentInsight emptyInsight() {
        return new StudentInsight();
    }

    private static StudentInsight insightWith(StudentProfile profile) {
        StudentInsight in = new StudentInsight();
        in.setProfile(profile);
        return in;
    }

    /** A StudentProfile builder via explicit positional args, kept terse with named helpers below. */
    private static StudentProfile fullProfile() {
        return new StudentProfile(
                2024, "B.Tech CSE", "8.5 CGPA", 0, 0, 30,
                "Germany", "Computer Science", "Fall 2026", "SDE role",
                "Better career", "IELTS", "7.5", "flexible", "TU Munich");
    }

    private static StudentProfile profileBudgetOnly(int budget) {
        return new StudentProfile(null, null, null, null, null, budget,
                null, null, null, null, null, null, null, null, null);
    }

    private static University uni(String name, String country, Integer ranking, Double tuition,
                                  String requiredExam, Integer minScore) {
        University u = new University();
        u.setName(name);
        u.setCountry(country);
        u.setRanking(ranking);
        u.setTuitionLpa(tuition);
        u.setRequiredExam(requiredExam);
        u.setMinScore(minScore);
        return u;
    }

    private static List<String> listOf(int n, String prefix) {
        List<String> out = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            out.add(prefix + i);
        }
        return out;
    }

    /**
     * Full-control DecisionContext builder. Funnel ints + flags + the v2 fields (chat depth,
     * shortlist, catalog) are all explicit so each test can vary exactly one dimension.
     */
    private static DecisionContext ctx(StudentInsight insight, int shortlistCount, int likedCount,
                                       int removedCount, int documentsCount, int paymentsCount,
                                       boolean hasFinancing, boolean hasBooking, boolean attended,
                                       int chatMessageCount, List<University> shortlisted) {
        return new DecisionContext(
                "stu", LocalDate.of(2026, 6, 26), Stage.EXPLORING, insight,
                shortlistCount, likedCount, removedCount, documentsCount, paymentsCount,
                hasFinancing, hasBooking, attended,
                List.of(), Map.of(),
                chatMessageCount, shortlisted, List.of());
    }

    /** Minimal cold context: empty insight, no activity. */
    private static DecisionContext coldCtx() {
        return ctx(emptyInsight(), 0, 0, 0, 0, 0, false, false, false, 0, List.of());
    }

    // ═════════════════════════════════════════════════════════════════════════
    // INTEREST
    // ═════════════════════════════════════════════════════════════════════════

    @Test
    void interest_zeroActivity_isZero() {
        int s = interestScorer.score(coldCtx()).interest();
        assertEquals(0, s);
    }

    @Test
    void interest_zeroActivity_hasNoContributions() {
        assertTrue(interestScorer.score(coldCtx()).contributions().isEmpty());
    }

    @Test
    void interest_heavyExplorer_isHigh() {
        StudentInsight in = emptyInsight();
        in.setTimeSpentSec(900);                       // → min(20,30)=20
        in.setUniversitiesViewed(listOf(10, "u"));      // → min(18,30)=18
        in.setUniversitiesCompared(listOf(5, "c"));     // → min(12,30)=12
        in.setFiltersApplied(listOf(8, "f"));           // → min(10,28)=10
        DecisionContext c = ctx(in, 5, 5, 0, 0, 0, false, false, false, 12, List.of());
        // liked min(16,20)=16, shortlist min(16,25)=16, chat min(18,30)=18 → clamps at 100
        int s = interestScorer.score(c).interest();
        assertTrue(s >= 90 && s <= 100, "heavy explorer interest expected 90..100 but was " + s);
    }

    @Test
    void interest_timeSpentInIsolation() {
        StudentInsight in = emptyInsight();
        in.setTimeSpentSec(300);                         // round(300/30)=10
        int s = interestScorer.score(ctx(in, 0, 0, 0, 0, 0, false, false, false, 0, List.of())).interest();
        assertEquals(10, s);
    }

    @Test
    void interest_timeSpentSaturatesAt20() {
        StudentInsight in = emptyInsight();
        in.setTimeSpentSec(100000);                      // min(20, huge) = 20
        int s = interestScorer.score(ctx(in, 0, 0, 0, 0, 0, false, false, false, 0, List.of())).interest();
        assertEquals(20, s);
    }

    @Test
    void interest_universitiesViewedInIsolation() {
        StudentInsight in = emptyInsight();
        in.setUniversitiesViewed(listOf(4, "u"));        // min(18, 12) = 12
        int s = interestScorer.score(ctx(in, 0, 0, 0, 0, 0, false, false, false, 0, List.of())).interest();
        assertEquals(12, s);
    }

    @Test
    void interest_universitiesViewedSaturatesAt18() {
        StudentInsight in = emptyInsight();
        in.setUniversitiesViewed(listOf(50, "u"));       // min(18, 150) = 18
        int s = interestScorer.score(ctx(in, 0, 0, 0, 0, 0, false, false, false, 0, List.of())).interest();
        assertEquals(18, s);
    }

    @Test
    void interest_likedInIsolation() {
        int s = interestScorer.score(ctx(emptyInsight(), 0, 3, 0, 0, 0, false, false, false, 0, List.of())).interest();
        assertEquals(12, s);                             // min(16, 12)
    }

    @Test
    void interest_likedSaturatesAt16() {
        int s = interestScorer.score(ctx(emptyInsight(), 0, 99, 0, 0, 0, false, false, false, 0, List.of())).interest();
        assertEquals(16, s);
    }

    @Test
    void interest_shortlistInIsolation() {
        int s = interestScorer.score(ctx(emptyInsight(), 2, 0, 0, 0, 0, false, false, false, 0, List.of())).interest();
        assertEquals(10, s);                             // min(16, 10)
    }

    @Test
    void interest_shortlistSaturatesAt16() {
        int s = interestScorer.score(ctx(emptyInsight(), 99, 0, 0, 0, 0, false, false, false, 0, List.of())).interest();
        assertEquals(16, s);
    }

    @Test
    void interest_filtersInIsolation() {
        StudentInsight in = emptyInsight();
        in.setFiltersApplied(listOf(2, "f"));            // round(2*3.5)=7
        int s = interestScorer.score(ctx(in, 0, 0, 0, 0, 0, false, false, false, 0, List.of())).interest();
        assertEquals(7, s);
    }

    @Test
    void interest_filtersSaturateAt10() {
        StudentInsight in = emptyInsight();
        in.setFiltersApplied(listOf(20, "f"));           // min(10, 70)
        int s = interestScorer.score(ctx(in, 0, 0, 0, 0, 0, false, false, false, 0, List.of())).interest();
        assertEquals(10, s);
    }

    @Test
    void interest_comparisonsInIsolation() {
        StudentInsight in = emptyInsight();
        in.setUniversitiesCompared(listOf(1, "c"));      // min(12, 6) = 6
        int s = interestScorer.score(ctx(in, 0, 0, 0, 0, 0, false, false, false, 0, List.of())).interest();
        assertEquals(6, s);
    }

    @Test
    void interest_comparisonsSaturateAt12() {
        StudentInsight in = emptyInsight();
        in.setUniversitiesCompared(listOf(9, "c"));      // min(12, 54)
        int s = interestScorer.score(ctx(in, 0, 0, 0, 0, 0, false, false, false, 0, List.of())).interest();
        assertEquals(12, s);
    }

    @Test
    void interest_chatDepthInIsolation() {
        int s = interestScorer.score(ctx(emptyInsight(), 0, 0, 0, 0, 0, false, false, false, 4, List.of())).interest();
        assertEquals(10, s);                             // round(4*2.5)=10
    }

    @Test
    void interest_chatDepthSaturatesAt18() {
        int s = interestScorer.score(ctx(emptyInsight(), 0, 0, 0, 0, 0, false, false, false, 50, List.of())).interest();
        assertEquals(18, s);
    }

    @Test
    void interest_moderateExplorer_isMidRange() {
        StudentInsight in = emptyInsight();
        in.setTimeSpentSec(150);                         // 5
        in.setUniversitiesViewed(listOf(2, "u"));         // 6
        int s = interestScorer.score(ctx(in, 1, 1, 0, 0, 0, false, false, false, 2, List.of())).interest();
        // 5 + 6 + liked4 + shortlist5 + chat5 = 25
        assertTrue(s >= 20 && s <= 35, "moderate interest expected 20..35 but was " + s);
    }

    // ═════════════════════════════════════════════════════════════════════════
    // TRUST
    // ═════════════════════════════════════════════════════════════════════════

    @Test
    void trust_cold_isZero() {
        int s = trustScorer.score(coldCtx()).trust();
        assertEquals(0, s);
    }

    @Test
    void trust_richRelationship_isHigh() {
        StudentInsight in = insightWith(fullProfile());  // 15 fields → min(20, round(37.5))=20
        in.setFinancialConcern(ConcernLevel.HIGH);
        in.setVisaConcern(ConcernLevel.MEDIUM);          // 2 concerns → openness min(10,10)=10
        DecisionContext c = ctx(in, 0, 0, 0, 3, 0, true, true, true, 10, List.of());
        // chat min(22,30)=22, profile 20, booking 18, attend 16, docs min(12,12)=12, fin 6, openness 10
        int s = trustScorer.score(c).trust();
        assertTrue(s >= 90 && s <= 100, "rich trust expected 90..100 but was " + s);
    }

    @Test
    void trust_chatDepthInIsolation() {
        int s = trustScorer.score(ctx(emptyInsight(), 0, 0, 0, 0, 0, false, false, false, 5, List.of())).trust();
        assertEquals(15, s);                             // min(22, 15)
    }

    @Test
    void trust_chatDepthSaturatesAt22() {
        int s = trustScorer.score(ctx(emptyInsight(), 0, 0, 0, 0, 0, false, false, false, 30, List.of())).trust();
        assertEquals(22, s);
    }

    @Test
    void trust_profileSharedInIsolation() {
        StudentInsight in = insightWith(profileBudgetOnly(20)); // 1 field → round(2.5)=3
        int s = trustScorer.score(ctx(in, 0, 0, 0, 0, 0, false, false, false, 0, List.of())).trust();
        assertEquals(3, s);
    }

    @Test
    void trust_profileSharedSaturatesAt20() {
        int s = trustScorer.score(ctx(insightWith(fullProfile()), 0, 0, 0, 0, 0, false, false, false, 0, List.of())).trust();
        assertEquals(20, s);                             // 15 fields → min(20, round(37.5))
    }

    @Test
    void trust_bookingInIsolation() {
        int s = trustScorer.score(ctx(emptyInsight(), 0, 0, 0, 0, 0, false, true, false, 0, List.of())).trust();
        assertEquals(18, s);
    }

    @Test
    void trust_attendanceInIsolation() {
        int s = trustScorer.score(ctx(emptyInsight(), 0, 0, 0, 0, 0, false, false, true, 0, List.of())).trust();
        assertEquals(16, s);
    }

    @Test
    void trust_documentsInIsolation() {
        int s = trustScorer.score(ctx(emptyInsight(), 0, 0, 0, 2, 0, false, false, false, 0, List.of())).trust();
        assertEquals(8, s);                              // min(12, 8)
    }

    @Test
    void trust_documentsSaturateAt12() {
        int s = trustScorer.score(ctx(emptyInsight(), 0, 0, 0, 10, 0, false, false, false, 0, List.of())).trust();
        assertEquals(12, s);
    }

    @Test
    void trust_financingInIsolation() {
        int s = trustScorer.score(ctx(emptyInsight(), 0, 0, 0, 0, 0, true, false, false, 0, List.of())).trust();
        assertEquals(6, s);
    }

    @Test
    void trust_opennessInIsolation() {
        StudentInsight in = emptyInsight();
        in.setFinancialConcern(ConcernLevel.LOW);        // 1 raised → min(10,5)=5
        int s = trustScorer.score(ctx(in, 0, 0, 0, 0, 0, false, false, false, 0, List.of())).trust();
        assertEquals(5, s);
    }

    @Test
    void trust_opennessSaturatesAt10() {
        StudentInsight in = emptyInsight();
        in.setFinancialConcern(ConcernLevel.LOW);
        in.setRoiConcern(ConcernLevel.MEDIUM);
        in.setVisaConcern(ConcernLevel.HIGH);            // 3 raised → min(10,15)=10
        int s = trustScorer.score(ctx(in, 0, 0, 0, 0, 0, false, false, false, 0, List.of())).trust();
        assertEquals(10, s);
    }

    @Test
    void trust_removalsPenaltyReducesScore() {
        // booking(18) alone = 18; add removals → penalty subtracts.
        int withoutRemoval = trustScorer.score(
                ctx(emptyInsight(), 0, 0, 0, 0, 0, false, true, false, 0, List.of())).trust();
        int withRemoval = trustScorer.score(
                ctx(emptyInsight(), 0, 0, 2, 0, 0, false, true, false, 0, List.of())).trust();
        assertEquals(18, withoutRemoval);
        assertEquals(10, withRemoval);                   // 18 - min(10, 8) = 10
        assertTrue(withRemoval < withoutRemoval);
    }

    @Test
    void trust_removalsPenaltySaturatesAtMinus10() {
        int s = trustScorer.score(ctx(emptyInsight(), 0, 0, 99, 0, 0, false, true, true, 0, List.of())).trust();
        // 18 + 16 - 10 = 24
        assertEquals(24, s);
    }

    @Test
    void trust_neverNegative() {
        // only removals, nothing positive → clamps at 0
        int s = trustScorer.score(ctx(emptyInsight(), 0, 0, 5, 0, 0, false, false, false, 0, List.of())).trust();
        assertEquals(0, s);
    }

    @Test
    void trust_bookedAndAttended_isMidHigh() {
        int s = trustScorer.score(ctx(emptyInsight(), 0, 0, 0, 0, 0, false, true, true, 0, List.of())).trust();
        assertTrue(s >= 30 && s <= 40, "booked+attended trust expected 30..40 but was " + s);
    }

    // ═════════════════════════════════════════════════════════════════════════
    // PROFILE FIT
    // ═════════════════════════════════════════════════════════════════════════

    @Test
    void profileFit_noShortlist_isZeroNotAssessable() {
        ProfileFitScorer.Scored s = profileFitScorer.score(
                ctx(insightWith(fullProfile()), 0, 0, 0, 0, 0, false, false, false, 0, List.of()));
        assertEquals(0, s.profileFit());
        assertEquals(1, s.contributions().size());
        assertEquals("No shortlist yet — fit not assessable", s.contributions().get(0).signal());
    }

    @Test
    void profileFit_emptyProfile_isZeroNotAssessable() {
        ProfileFitScorer.Scored s = profileFitScorer.score(
                ctx(emptyInsight(), 1, 0, 0, 0, 0, false, false, false, 0,
                        List.of(uni("X", "Germany", 10, 20.0, null, null))));
        assertEquals(0, s.profileFit());
    }

    @Test
    void profileFit_excellentMatch_isHigh() {
        // budget 30 >> tuition 15 (budget match 100), CGPA 8.5 + rank 10 (academic 100),
        // backlogs 0 (100), IELTS present rank uni needs IELTS 6 score 7.5 (english 100),
        // country Germany matches (100). → all 100 → 100.
        University u = uni("TU", "Germany", 10, 15.0, "IELTS", 6);
        ProfileFitScorer.Scored s = profileFitScorer.score(
                ctx(insightWith(fullProfile()), 1, 0, 0, 0, 0, false, false, false, 0, List.of(u)));
        assertTrue(s.profileFit() >= 90 && s.profileFit() <= 100,
                "excellent fit expected 90..100 but was " + s.profileFit());
    }

    @Test
    void profileFit_poorMatch_isLow() {
        // over-budget (tuition 80 vs budget 10 → 20), high backlogs (rank 5 → 35),
        // no IELTS (45), country mismatch no flexibility (45), weak CGPA on top school (30).
        StudentProfile p = new StudentProfile(2024, "B.Com", "5.0 CGPA", 8, 0, 10,
                "Canada", "Finance", "Fall 2026", "Analyst", "growth", "NONE", null, null, null);
        University u = uni("Top", "USA", 5, 80.0, "IELTS", 6);
        int s = profileFitScorer.score(
                ctx(insightWith(p), 1, 0, 0, 0, 0, false, false, false, 0, List.of(u))).profileFit();
        // 0.30*20 + 0.25*30 + 0.15*35 + 0.15*45 + 0.10*45 = 6+7.5+5.25+6.75+4.5 = 30
        assertTrue(s >= 20 && s <= 40, "poor fit expected 20..40 but was " + s);
    }

    @Test
    void profileFit_highCgpaLowBudget_isMedium() {
        // great CGPA (academic 90/100 on non-top, or 100 on top), but tuition slightly over budget.
        // budget 18, tuition 20 → within 1.25*18=22.5 → 60. CGPA 8.5 rank 25 → academic 90.
        // backlogs 0 → 100. IELTS present → 100. country match → 100.
        StudentProfile p = new StudentProfile(2024, "B.Tech", "8.5 CGPA", 0, 0, 18,
                "Germany", "CS", "Fall 2026", "SDE", "career", "IELTS", "7.5", "rigid", "TUM");
        University u = uni("Mid", "Germany", 25, 20.0, "IELTS", 6);
        int s = profileFitScorer.score(
                ctx(insightWith(p), 1, 0, 0, 0, 0, false, false, false, 0, List.of(u))).profileFit();
        // 0.30*60 + 0.25*90 + 0.15*100 + 0.15*100 + 0.10*100 = 18+22.5+15+15+10 = 80.5 → 81
        assertTrue(s >= 70 && s <= 90, "high-cgpa low-budget fit expected 70..90 but was " + s);
    }

    @Test
    void profileFit_averagesAcrossShortlist() {
        // One perfect, one over-budget — average lands between.
        University good = uni("Good", "Germany", 10, 15.0, "IELTS", 6);
        University bad = uni("Bad", "Germany", 10, 90.0, "IELTS", 6);   // budget 30, 90 over → 20
        int both = profileFitScorer.score(
                ctx(insightWith(fullProfile()), 2, 0, 0, 0, 0, false, false, false, 0, List.of(good, bad))).profileFit();
        int onlyGood = profileFitScorer.score(
                ctx(insightWith(fullProfile()), 1, 0, 0, 0, 0, false, false, false, 0, List.of(good))).profileFit();
        assertTrue(both < onlyGood, "averaged-in over-budget uni should drop fit (" + both + " vs " + onlyGood + ")");
        assertTrue(both >= 60 && both <= 90);
    }

    @Test
    void profileFit_nullBudget_neutralBudgetComponent() {
        // budget null → budget component neutral 60. Everything else strong.
        StudentProfile p = new StudentProfile(2024, "B.Tech", "8.5 CGPA", 0, 0, null,
                "Germany", "CS", "Fall 2026", "SDE", "career", "IELTS", "7.5", "flexible", "TUM");
        University u = uni("X", "Germany", 10, 15.0, "IELTS", 6);
        int s = profileFitScorer.score(
                ctx(insightWith(p), 1, 0, 0, 0, 0, false, false, false, 0, List.of(u))).profileFit();
        // 0.30*60 + 0.25*100 + 0.15*100 + 0.15*100 + 0.10*100 = 18+25+15+15+10 = 83
        assertTrue(s >= 75 && s <= 90, "null-budget neutral fit expected 75..90 but was " + s);
    }

    @Test
    void profileFit_unparseableCgpa_neutralAcademic() {
        StudentProfile p = new StudentProfile(2024, "B.Tech", "first class", 0, 0, 30,
                "Germany", "CS", "Fall 2026", "SDE", "career", "IELTS", "7.5", "flexible", "TUM");
        University u = uni("X", "Germany", 10, 15.0, "IELTS", 6);
        int s = profileFitScorer.score(
                ctx(insightWith(p), 1, 0, 0, 0, 0, false, false, false, 0, List.of(u))).profileFit();
        // academic neutral 60: 0.30*100+0.25*60+0.15*100+0.15*100+0.10*100 = 30+15+15+15+10 = 85
        assertTrue(s >= 78 && s <= 92, "unparseable-cgpa fit expected 78..92 but was " + s);
    }

    @Test
    void profileFit_percentageNotation_normalisedToCgpa() {
        // 82% → 8.2 cgpa (top tier). rank 10 → academic 100.
        StudentProfile p = new StudentProfile(2024, "B.Tech", "82%", 0, 0, 30,
                "Germany", "CS", "Fall 2026", "SDE", "career", "IELTS", "7.5", "flexible", "TUM");
        University u = uni("X", "Germany", 10, 15.0, "IELTS", 6);
        int s = profileFitScorer.score(
                ctx(insightWith(p), 1, 0, 0, 0, 0, false, false, false, 0, List.of(u))).profileFit();
        assertTrue(s >= 95 && s <= 100, "82% top-tier fit expected 95..100 but was " + s);
    }

    @Test
    void profileFit_flexibleCountry_partialCredit() {
        // country mismatch but flexible → 70 (vs 45 rigid).
        StudentProfile flex = new StudentProfile(2024, "B.Tech", "8.5 CGPA", 0, 0, 30,
                "Canada", "CS", "Fall 2026", "SDE", "career", "IELTS", "7.5", "I am flexible", "TUM");
        StudentProfile rigid = new StudentProfile(2024, "B.Tech", "8.5 CGPA", 0, 0, 30,
                "Canada", "CS", "Fall 2026", "SDE", "career", "IELTS", "7.5", "no", "TUM");
        University u = uni("X", "Germany", 10, 15.0, "IELTS", 6);
        int flexS = profileFitScorer.score(
                ctx(insightWith(flex), 1, 0, 0, 0, 0, false, false, false, 0, List.of(u))).profileFit();
        int rigidS = profileFitScorer.score(
                ctx(insightWith(rigid), 1, 0, 0, 0, 0, false, false, false, 0, List.of(u))).profileFit();
        assertTrue(flexS > rigidS, "flexible should out-score rigid (" + flexS + " vs " + rigidS + ")");
    }

    @Test
    void profileFit_contributionsSumToScore() {
        University u = uni("X", "Germany", 10, 15.0, "IELTS", 6);
        ProfileFitScorer.Scored s = profileFitScorer.score(
                ctx(insightWith(fullProfile()), 1, 0, 0, 0, 0, false, false, false, 0, List.of(u)));
        int sum = s.contributions().stream().mapToInt(c -> c.points()).sum();
        // contributions sum equals the (pre-clamp) total; for this case it is the final score.
        assertEquals(s.profileFit(), Math.min(100, Math.max(0, sum)));
    }

    // ═════════════════════════════════════════════════════════════════════════
    // CONFIDENCE (understanding) — NO AI dependence
    // ═════════════════════════════════════════════════════════════════════════

    @Test
    void confidence_emptyProfileNoChat_isLow() {
        int s = confidenceCalculator.baseConfidence(coldCtx(), null);
        assertEquals(20, s);                              // baseline only
    }

    @Test
    void confidence_fullProfileDeepChatDenseFunnel_isHigh() {
        StudentInsight in = insightWith(fullProfile());
        in.setConversationSummary("Rich summary of the conversation.");
        // profile 15 → min(30,45)=30; chat 10 → min(20,30)=20; funnel many → min(20,..)=20;
        // summary +5; baseline 20 → 95
        DecisionContext c = ctx(in, 4, 3, 0, 2, 1, true, true, true, 10, List.of());
        int s = confidenceCalculator.baseConfidence(c, null);
        assertTrue(s >= 90 && s <= 100, "high confidence expected 90..100 but was " + s);
    }

    @Test
    void confidence_profileFieldsSaturateAt30() {
        // 15 fields * 3 = 45 → capped 30. baseline 20 → 50, no other signals.
        int s = confidenceCalculator.baseConfidence(
                ctx(insightWith(fullProfile()), 0, 0, 0, 0, 0, false, false, false, 0, List.of()), null);
        assertEquals(50, s);
    }

    @Test
    void confidence_chatDepthSaturatesAt20() {
        // chat 20*3=60 → capped 20. baseline 20 → 40.
        int s = confidenceCalculator.baseConfidence(coldCtxWithChat(20), null);
        assertEquals(40, s);
    }

    private static DecisionContext coldCtxWithChat(int chat) {
        return ctx(emptyInsight(), 0, 0, 0, 0, 0, false, false, false, chat, List.of());
    }

    @Test
    void confidence_funnelDensitySaturatesAt20() {
        // 7 funnel signals * 4 = 28 → capped 20. baseline 20 → 40.
        int s = confidenceCalculator.baseConfidence(
                ctx(emptyInsight(), 3, 2, 0, 2, 1, true, true, true, 0, List.of()), null);
        assertEquals(40, s);
    }

    @Test
    void confidence_summaryAddsFive() {
        StudentInsight in = emptyInsight();
        in.setConversationSummary("present");
        int withSummary = confidenceCalculator.baseConfidence(
                ctx(in, 0, 0, 0, 0, 0, false, false, false, 0, List.of()), null);
        assertEquals(25, withSummary);                    // 20 + 5
    }

    @Test
    void confidence_blockerAddsFive() {
        int withBlocker = confidenceCalculator.baseConfidence(coldCtx(),
                com.leap.sdi.common.enums.BlockerType.FINANCIAL);
        assertEquals(25, withBlocker);                    // 20 + 5
    }

    @Test
    void confidence_noneBlocker_noBonus() {
        int s = confidenceCalculator.baseConfidence(coldCtx(),
                com.leap.sdi.common.enums.BlockerType.NONE);
        assertEquals(20, s);
    }

    @Test
    void confidence_doesNotReadAiInsightLevels() {
        // Set the AI numbers high; confidence must ignore them entirely.
        StudentInsight in = emptyInsight();
        in.setConfidenceLevel(99);
        in.setTrustLevel(99);
        in.setEngagementLevel(99);
        int s = confidenceCalculator.baseConfidence(
                ctx(in, 0, 0, 0, 0, 0, false, false, false, 0, List.of()), null);
        assertEquals(20, s);                              // still baseline only — AI ignored
    }

    @Test
    void confidence_neverExceeds100() {
        StudentInsight in = insightWith(fullProfile());
        in.setConversationSummary("rich");
        DecisionContext c = new DecisionContext("stu", LocalDate.of(2026, 6, 26), Stage.APPLICATION, in,
                9, 9, 0, 9, 9, true, true, true,
                List.of(new com.leap.sdi.entity.Outcome()), Map.of(),
                30, List.of(), List.of());
        int s = confidenceCalculator.baseConfidence(c, com.leap.sdi.common.enums.BlockerType.FINANCIAL);
        assertTrue(s <= 100, "confidence must clamp at 100 but was " + s);
    }

    @Test
    void confidence_priorOutcomesAddFive() {
        DecisionContext c = new DecisionContext("stu", LocalDate.of(2026, 6, 26), Stage.EXPLORING, emptyInsight(),
                0, 0, 0, 0, 0, false, false, false,
                List.of(new com.leap.sdi.entity.Outcome()), Map.of(),
                0, List.of(), List.of());
        int s = confidenceCalculator.baseConfidence(c, null);
        assertEquals(25, s);                              // 20 + 5 prior outcomes
    }

    // ═════════════════════════════════════════════════════════════════════════
    // CONCERN SEVERITY
    // ═════════════════════════════════════════════════════════════════════════

    @Test
    void concern_notRaised_allNone() {
        ConcernSeverityDeriver.Derived d = concernSeverityDeriver.derive(coldCtx());
        assertEquals(ConcernLevel.NONE, d.financial());
        assertEquals(ConcernLevel.NONE, d.roi());
        assertEquals(ConcernLevel.NONE, d.visa());
        assertEquals(ConcernLevel.NONE, d.placement());
        assertEquals(ConcernLevel.NONE, d.country());
        assertEquals(ConcernLevel.NONE, d.courseFit());
    }

    @Test
    void concern_financialRaisedBudgetBelowMinTuition_isHigh() {
        StudentInsight in = insightWith(profileBudgetOnly(10));
        in.setFinancialConcern(ConcernLevel.LOW);         // raised
        University u = uni("X", "USA", 5, 40.0, null, null); // minTuition 40 > budget 10
        ConcernSeverityDeriver.Derived d = concernSeverityDeriver.derive(
                ctx(in, 1, 0, 0, 0, 0, false, false, false, 0, List.of(u)));
        assertEquals(ConcernLevel.HIGH, d.financial());
    }

    @Test
    void concern_financialRaisedScholarshipInterest_isMedium() {
        StudentInsight in = insightWith(profileBudgetOnly(100));
        in.setFinancialConcern(ConcernLevel.MEDIUM);
        in.setScholarshipInterest(Boolean.TRUE);
        University u = uni("X", "USA", 5, 20.0, null, null); // budget 100 not < 20
        ConcernSeverityDeriver.Derived d = concernSeverityDeriver.derive(
                ctx(in, 1, 0, 0, 0, 0, false, false, false, 0, List.of(u)));
        assertEquals(ConcernLevel.MEDIUM, d.financial());
    }

    @Test
    void concern_financialRaisedNoTrigger_isLow() {
        StudentInsight in = emptyInsight();
        in.setFinancialConcern(ConcernLevel.HIGH);        // raised, but no budget/scholarship/shortlist
        ConcernSeverityDeriver.Derived d = concernSeverityDeriver.derive(
                ctx(in, 0, 0, 0, 0, 0, false, false, false, 0, List.of()));
        assertEquals(ConcernLevel.LOW, d.financial());
    }

    @Test
    void concern_visaRaised_isMedium() {
        StudentInsight in = emptyInsight();
        in.setVisaConcern(ConcernLevel.LOW);
        ConcernSeverityDeriver.Derived d = concernSeverityDeriver.derive(
                ctx(in, 0, 0, 0, 0, 0, false, false, false, 0, List.of()));
        assertEquals(ConcernLevel.MEDIUM, d.visa());
    }

    @Test
    void concern_visaNotRaised_isNone() {
        ConcernSeverityDeriver.Derived d = concernSeverityDeriver.derive(coldCtx());
        assertEquals(ConcernLevel.NONE, d.visa());
    }

    @Test
    void concern_countryRaisedNoPreference_isHigh() {
        StudentInsight in = emptyInsight();               // no profile → no countryPreference
        in.setCountryConcern(ConcernLevel.LOW);
        ConcernSeverityDeriver.Derived d = concernSeverityDeriver.derive(
                ctx(in, 0, 0, 0, 0, 0, false, false, false, 0, List.of()));
        assertEquals(ConcernLevel.HIGH, d.country());
    }

    @Test
    void concern_countryRaisedWithPreference_isMedium() {
        StudentInsight in = insightWith(fullProfile());   // countryPreference "Germany"
        in.setCountryConcern(ConcernLevel.LOW);
        ConcernSeverityDeriver.Derived d = concernSeverityDeriver.derive(
                ctx(in, 0, 0, 0, 0, 0, false, false, false, 0, List.of()));
        assertEquals(ConcernLevel.MEDIUM, d.country());
    }

    @Test
    void concern_courseFitRaisedManyRemovals_isHigh() {
        StudentInsight in = emptyInsight();
        in.setCourseFitConcern(ConcernLevel.LOW);
        ConcernSeverityDeriver.Derived d = concernSeverityDeriver.derive(
                ctx(in, 0, 0, 2, 0, 0, false, false, false, 0, List.of()));
        assertEquals(ConcernLevel.HIGH, d.courseFit());
    }

    @Test
    void concern_courseFitRaisedFewRemovals_isMedium() {
        StudentInsight in = emptyInsight();
        in.setCourseFitConcern(ConcernLevel.LOW);
        ConcernSeverityDeriver.Derived d = concernSeverityDeriver.derive(
                ctx(in, 0, 0, 1, 0, 0, false, false, false, 0, List.of()));
        assertEquals(ConcernLevel.MEDIUM, d.courseFit());
    }

    @Test
    void concern_roiRaisedHighRankUni_isMedium() {
        StudentInsight in = emptyInsight();
        in.setRoiConcern(ConcernLevel.LOW);
        University u = uni("Low", "USA", 50, 20.0, null, null); // rank 50 > 35
        ConcernSeverityDeriver.Derived d = concernSeverityDeriver.derive(
                ctx(in, 1, 0, 0, 0, 0, false, false, false, 0, List.of(u)));
        assertEquals(ConcernLevel.MEDIUM, d.roi());
    }

    @Test
    void concern_roiRaisedTopRankUni_isLow() {
        StudentInsight in = emptyInsight();
        in.setRoiConcern(ConcernLevel.LOW);
        University u = uni("Top", "USA", 10, 20.0, null, null); // rank 10 not > 35
        ConcernSeverityDeriver.Derived d = concernSeverityDeriver.derive(
                ctx(in, 1, 0, 0, 0, 0, false, false, false, 0, List.of(u)));
        assertEquals(ConcernLevel.LOW, d.roi());
    }

    @Test
    void concern_placementRaisedHighRankUni_isMedium() {
        StudentInsight in = emptyInsight();
        in.setPlacementConcern(ConcernLevel.LOW);
        University u = uni("Low", "USA", 99, 20.0, null, null);
        ConcernSeverityDeriver.Derived d = concernSeverityDeriver.derive(
                ctx(in, 1, 0, 0, 0, 0, false, false, false, 0, List.of(u)));
        assertEquals(ConcernLevel.MEDIUM, d.placement());
    }

    @Test
    void concern_noneLevelTreatedAsNotRaised() {
        StudentInsight in = emptyInsight();
        in.setFinancialConcern(ConcernLevel.NONE);        // explicitly NONE = not raised
        in.setVisaConcern(ConcernLevel.NONE);
        ConcernSeverityDeriver.Derived d = concernSeverityDeriver.derive(
                ctx(in, 0, 0, 0, 0, 0, false, false, false, 0, List.of()));
        assertEquals(ConcernLevel.NONE, d.financial());
        assertEquals(ConcernLevel.NONE, d.visa());
    }

    // ═════════════════════════════════════════════════════════════════════════
    // STABILITY — determinism + dimension isolation (CRITICAL)
    // ═════════════════════════════════════════════════════════════════════════

    @Test
    void stability_identicalContexts_produceIdenticalInterest() {
        DecisionContext a = richContext();
        DecisionContext b = richContext();
        assertEquals(interestScorer.score(a).interest(), interestScorer.score(b).interest());
    }

    @Test
    void stability_identicalContexts_produceIdenticalTrust() {
        assertEquals(trustScorer.score(richContext()).trust(), trustScorer.score(richContext()).trust());
    }

    @Test
    void stability_identicalContexts_produceIdenticalProfileFit() {
        assertEquals(profileFitScorer.score(richContext()).profileFit(),
                profileFitScorer.score(richContext()).profileFit());
    }

    @Test
    void stability_identicalContexts_produceIdenticalConfidence() {
        assertEquals(confidenceCalculator.baseConfidence(richContext(), null),
                confidenceCalculator.baseConfidence(richContext(), null));
    }

    @Test
    void stability_repeatedScoring_isStableAcrossManyRuns() {
        DecisionContext c = richContext();
        int first = interestScorer.score(c).interest();
        for (int i = 0; i < 20; i++) {
            assertEquals(first, interestScorer.score(c).interest());
        }
    }

    @Test
    void stability_changingOnlyBudget_doesNotChangeTrust() {
        StudentProfile lowBudget = new StudentProfile(2024, "B.Tech", "8.5 CGPA", 0, 0, 10,
                "Germany", "CS", "Fall 2026", "SDE", "career", "IELTS", "7.5", "flexible", "TUM");
        StudentProfile highBudget = new StudentProfile(2024, "B.Tech", "8.5 CGPA", 0, 0, 90,
                "Germany", "CS", "Fall 2026", "SDE", "career", "IELTS", "7.5", "flexible", "TUM");
        int trustLow = trustScorer.score(
                ctx(insightWith(lowBudget), 0, 0, 0, 0, 0, false, true, false, 5, List.of())).trust();
        int trustHigh = trustScorer.score(
                ctx(insightWith(highBudget), 0, 0, 0, 0, 0, false, true, false, 5, List.of())).trust();
        assertEquals(trustLow, trustHigh, "budget must not affect trust (relationship dimension)");
    }

    @Test
    void stability_changingOnlyIelts_doesNotChangeInterest() {
        StudentProfile withIelts = fullProfile();
        StudentProfile noIelts = new StudentProfile(2024, "B.Tech CSE", "8.5 CGPA", 0, 0, 30,
                "Germany", "Computer Science", "Fall 2026", "SDE role", "Better career",
                "NONE", null, "flexible", "TU Munich");
        StudentInsight a = insightWith(withIelts);
        a.setUniversitiesViewed(listOf(3, "u"));
        StudentInsight b = insightWith(noIelts);
        b.setUniversitiesViewed(listOf(3, "u"));
        int interestWith = interestScorer.score(
                ctx(a, 2, 2, 0, 0, 0, false, false, false, 4, List.of())).interest();
        int interestNo = interestScorer.score(
                ctx(b, 2, 2, 0, 0, 0, false, false, false, 4, List.of())).interest();
        assertEquals(interestWith, interestNo, "IELTS must not affect interest (exploration dimension)");
    }

    @Test
    void stability_changingOnlyCourse_doesNotChangeInterest() {
        StudentProfile courseA = new StudentProfile(2024, "B.Tech", "8.5 CGPA", 0, 0, 30,
                "Germany", "Computer Science", "Fall 2026", "SDE", "career", "IELTS", "7.5", "flexible", "TUM");
        StudentProfile courseB = new StudentProfile(2024, "B.Tech", "8.5 CGPA", 0, 0, 30,
                "Germany", "Data Science", "Fall 2026", "SDE", "career", "IELTS", "7.5", "flexible", "TUM");
        StudentInsight a = insightWith(courseA);
        a.setTimeSpentSec(120);
        StudentInsight b = insightWith(courseB);
        b.setTimeSpentSec(120);
        int interestA = interestScorer.score(ctx(a, 2, 1, 0, 0, 0, false, false, false, 3, List.of())).interest();
        int interestB = interestScorer.score(ctx(b, 2, 1, 0, 0, 0, false, false, false, 3, List.of())).interest();
        assertEquals(interestA, interestB, "course choice must not affect interest");
    }

    @Test
    void stability_changingOnlyCourse_doesNotChangeTrust() {
        StudentProfile courseA = new StudentProfile(2024, "B.Tech", "8.5 CGPA", 0, 0, 30,
                "Germany", "Computer Science", "Fall 2026", "SDE", "career", "IELTS", "7.5", "flexible", "TUM");
        StudentProfile courseB = new StudentProfile(2024, "B.Tech", "8.5 CGPA", 0, 0, 30,
                "Germany", "Mechanical", "Fall 2026", "SDE", "career", "IELTS", "7.5", "flexible", "TUM");
        int trustA = trustScorer.score(
                ctx(insightWith(courseA), 0, 0, 0, 2, 0, false, true, true, 6, List.of())).trust();
        int trustB = trustScorer.score(
                ctx(insightWith(courseB), 0, 0, 0, 2, 0, false, true, true, 6, List.of())).trust();
        assertEquals(trustA, trustB, "course choice must not affect trust");
    }

    @Test
    void stability_changingOnlyIelts_doesNotChangeConfidenceWhenFieldCountUnchanged() {
        // Both profiles have englishTest present (same field count), only the value differs.
        StudentProfile ieltsA = new StudentProfile(2024, "B.Tech", "8.5 CGPA", 0, 0, 30,
                "Germany", "CS", "Fall 2026", "SDE", "career", "IELTS", "7.5", "flexible", "TUM");
        StudentProfile ieltsB = new StudentProfile(2024, "B.Tech", "8.5 CGPA", 0, 0, 30,
                "Germany", "CS", "Fall 2026", "SDE", "career", "PTE", "65", "flexible", "TUM");
        int confA = confidenceCalculator.baseConfidence(
                ctx(insightWith(ieltsA), 0, 0, 0, 0, 0, false, false, false, 0, List.of()), null);
        int confB = confidenceCalculator.baseConfidence(
                ctx(insightWith(ieltsB), 0, 0, 0, 0, 0, false, false, false, 0, List.of()), null);
        assertEquals(confA, confB, "swapping IELTS↔PTE (same field count) must not move confidence");
    }

    @Test
    void stability_changingOnlyShortlistTuition_doesNotChangeInterest() {
        // ProfileFit / concern read shortlist tuition; Interest must not.
        University cheap = uni("Cheap", "Germany", 10, 5.0, "IELTS", 6);
        University pricey = uni("Pricey", "Germany", 10, 95.0, "IELTS", 6);
        int interestCheap = interestScorer.score(
                ctx(insightWith(fullProfile()), 1, 1, 0, 0, 0, false, false, false, 3, List.of(cheap))).interest();
        int interestPricey = interestScorer.score(
                ctx(insightWith(fullProfile()), 1, 1, 0, 0, 0, false, false, false, 3, List.of(pricey))).interest();
        assertEquals(interestCheap, interestPricey, "shortlist tuition must not affect interest");
    }

    @Test
    void stability_profileFitDeterministicAcrossRuns() {
        University u = uni("X", "Germany", 10, 15.0, "IELTS", 6);
        DecisionContext c = ctx(insightWith(fullProfile()), 1, 0, 0, 0, 0, false, false, false, 0, List.of(u));
        int first = profileFitScorer.score(c).profileFit();
        for (int i = 0; i < 10; i++) {
            assertEquals(first, profileFitScorer.score(c).profileFit());
        }
    }

    @Test
    void stability_concernDeterministicAcrossRuns() {
        StudentInsight in = insightWith(profileBudgetOnly(10));
        in.setFinancialConcern(ConcernLevel.LOW);
        University u = uni("X", "USA", 5, 40.0, null, null);
        DecisionContext c = ctx(in, 1, 0, 0, 0, 0, false, false, false, 0, List.of(u));
        ConcernLevel first = concernSeverityDeriver.derive(c).financial();
        for (int i = 0; i < 10; i++) {
            assertEquals(first, concernSeverityDeriver.derive(c).financial());
        }
    }

    /** A fully-populated context reused by stability tests. */
    private static DecisionContext richContext() {
        StudentInsight in = insightWith(fullProfile());
        in.setTimeSpentSec(300);
        in.setUniversitiesViewed(listOf(4, "u"));
        in.setUniversitiesCompared(listOf(2, "c"));
        in.setFiltersApplied(listOf(3, "f"));
        in.setFinancialConcern(ConcernLevel.MEDIUM);
        in.setConversationSummary("summary");
        University u = uni("TU", "Germany", 10, 15.0, "IELTS", 6);
        return ctx(in, 3, 2, 0, 2, 1, true, true, true, 8, List.of(u));
    }

    // ═════════════════════════════════════════════════════════════════════════
    // EDGE CASES
    // ═════════════════════════════════════════════════════════════════════════

    @Test
    void edge_noProfile_everythingLow() {
        DecisionContext c = coldCtx();
        assertEquals(0, interestScorer.score(c).interest());
        assertEquals(0, trustScorer.score(c).trust());
        assertEquals(0, profileFitScorer.score(c).profileFit());
        assertEquals(20, confidenceCalculator.baseConfidence(c, null)); // baseline floor
    }

    @Test
    void edge_onlyBudget_stillLow() {
        StudentInsight in = insightWith(profileBudgetOnly(30));
        DecisionContext c = ctx(in, 0, 0, 0, 0, 0, false, false, false, 0, List.of());
        assertEquals(0, interestScorer.score(c).interest());
        assertEquals(3, trustScorer.score(c).trust());                  // 1 profile field → 3
        assertEquals(0, profileFitScorer.score(c).profileFit());        // no shortlist
        assertEquals(23, confidenceCalculator.baseConfidence(c, null)); // 20 + min(30,3)=3
    }

    @Test
    void edge_completeExcellentProfile_highFitAndConfidence() {
        StudentInsight in = insightWith(fullProfile());
        in.setConversationSummary("rich summary");
        University u = uni("TU", "Germany", 10, 15.0, "IELTS", 6);
        DecisionContext c = ctx(in, 3, 3, 0, 2, 1, true, true, true, 10, List.of(u));
        int fit = profileFitScorer.score(c).profileFit();
        int conf = confidenceCalculator.baseConfidence(c, null);
        assertTrue(fit >= 90, "excellent profile fit expected >=90 but was " + fit);
        assertTrue(conf >= 90, "excellent profile confidence expected >=90 but was " + conf);
    }

    @Test
    void edge_nullInsight_doesNotThrow_interest() {
        DecisionContext c = new DecisionContext("stu", LocalDate.of(2026, 6, 26), Stage.EXPLORING, null,
                0, 0, 0, 0, 0, false, false, false, List.of(), Map.of(), 0, List.of(), List.of());
        assertEquals(0, interestScorer.score(c).interest());
    }

    @Test
    void edge_nullInsight_doesNotThrow_trust() {
        DecisionContext c = new DecisionContext("stu", LocalDate.of(2026, 6, 26), Stage.EXPLORING, null,
                0, 0, 0, 0, 0, false, false, false, List.of(), Map.of(), 0, List.of(), List.of());
        assertEquals(0, trustScorer.score(c).trust());
    }

    @Test
    void edge_nullInsight_doesNotThrow_confidence() {
        DecisionContext c = new DecisionContext("stu", LocalDate.of(2026, 6, 26), Stage.EXPLORING, null,
                0, 0, 0, 0, 0, false, false, false, List.of(), Map.of(), 0, List.of(), List.of());
        assertEquals(20, confidenceCalculator.baseConfidence(c, null));
    }

    @Test
    void edge_nullInsight_doesNotThrow_concern() {
        DecisionContext c = new DecisionContext("stu", LocalDate.of(2026, 6, 26), Stage.EXPLORING, null,
                0, 0, 0, 0, 0, false, false, false, List.of(), Map.of(), 0, List.of(), List.of());
        ConcernSeverityDeriver.Derived d = concernSeverityDeriver.derive(c);
        assertEquals(ConcernLevel.NONE, d.financial());
    }

    @Test
    void edge_emptyShortlistList_profileFitNotAssessable() {
        int s = profileFitScorer.score(
                ctx(insightWith(fullProfile()), 0, 0, 0, 0, 0, false, false, false, 0, new ArrayList<>())).profileFit();
        assertEquals(0, s);
    }

    @Test
    void edge_allScoresWithinZeroToHundred() {
        DecisionContext c = richContext();
        int interest = interestScorer.score(c).interest();
        int trust = trustScorer.score(c).trust();
        int fit = profileFitScorer.score(c).profileFit();
        int conf = confidenceCalculator.baseConfidence(c, null);
        for (int v : new int[]{interest, trust, fit, conf}) {
            assertTrue(v >= 0 && v <= 100, "score out of bounds: " + v);
        }
    }
}
