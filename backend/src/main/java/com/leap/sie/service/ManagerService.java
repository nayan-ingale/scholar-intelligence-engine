package com.leap.sie.service;

import com.leap.sie.common.enums.BlockerType;
import com.leap.sie.common.enums.ConcernLevel;
import com.leap.sie.common.enums.ReadinessBand;
import com.leap.sie.config.DemoClock;
import com.leap.sie.dto.response.DecisionSummary;
import com.leap.sie.dto.response.ManagerOpportunityResponse;
import com.leap.sie.dto.response.ManagerOpportunityResponse.ConcernDistributionRow;
import com.leap.sie.dto.response.ManagerOpportunityResponse.CounsellorLoadRow;
import com.leap.sie.dto.response.ManagerOpportunityResponse.DropoffRow;
import com.leap.sie.dto.response.ManagerOpportunityResponse.ExpectedConversion;
import com.leap.sie.dto.response.ManagerOpportunityResponse.RevenueRow;
import com.leap.sie.entity.Counsellor;
import com.leap.sie.entity.Decision;
import com.leap.sie.entity.Student;
import com.leap.sie.entity.StudentInsight;
import com.leap.sie.repository.StudentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Opportunity-first manager view (LLD §10): six panels framed around revenue/intent/conversion,
 * not vanity analytics — highest intent, highest revenue opportunity, financial-concern
 * distribution, counsellor load, drop-off reasons, expected conversion. Decisions are read from
 * the snapshot for the day (computed on demand if missing).
 */
@Service
public class ManagerService {

    /** Indicative gross revenue per converted student (demo figure, INR lakhs). */
    private static final double REVENUE_PER_CONVERSION = 1.5;

    private final StudentRepository students;
    private final DecisionService decisionService;
    private final DemoClock clock;

    public ManagerService(StudentRepository students, DecisionService decisionService, DemoClock clock) {
        this.students = students;
        this.decisionService = decisionService;
        this.clock = clock;
    }

    @Transactional
    public ManagerOpportunityResponse opportunities(LocalDate date) {
        LocalDate forDate = date != null ? date : clock.today();
        List<Row> rows = loadRows(forDate);

        List<DecisionSummary> highestIntent = rows.stream()
                .sorted(Comparator.comparingInt((Row r) -> r.readiness).reversed())
                .limit(5)
                .map(r -> r.summary)
                .toList();

        List<RevenueRow> highestRevenue = rows.stream()
                .map(r -> new RevenueRow(r.studentId, r.studentName, opportunityValue(r), r.band, r.blocker))
                .sorted(Comparator.comparingDouble(RevenueRow::expectedRevenue).reversed())
                .limit(5)
                .toList();

        List<ConcernDistributionRow> concernDist = financialConcernDistribution(rows);
        List<CounsellorLoadRow> load = counsellorLoad(rows);
        List<DropoffRow> dropoff = dropoffReasons(rows);
        ExpectedConversion expected = expectedConversion(rows);

        return new ManagerOpportunityResponse(highestIntent, highestRevenue, concernDist, load,
                dropoff, expected);
    }

    private List<Row> loadRows(LocalDate forDate) {
        List<Row> rows = new ArrayList<>();
        for (Student s : students.findAll()) {
            Decision d = decisionService.getOrComputeDecision(s.getId(), forDate);
            Counsellor c = s.getCounsellor();
            StudentInsight in = s.getInsight();
            ConcernLevel fin = in != null ? in.getFinancialConcern() : null;
            rows.add(new Row(s.getId(), s.getName(),
                    c != null ? c.getId() : null, c != null ? c.getName() : "Unassigned",
                    d.getReadiness(), d.getReadinessBand(), d.getPrimaryBlocker(),
                    fin == null ? ConcernLevel.NONE : fin,
                    s.getBudgetLpa() == null ? 0.0 : s.getBudgetLpa(),
                    BriefService.toSummary(d)));
        }
        return rows;
    }

    private double opportunityValue(Row r) {
        // Probability-of-conversion proxy (readiness/100) × indicative revenue, scaled by budget.
        double p = r.readiness / 100.0;
        double budgetFactor = 1.0 + Math.min(0.5, r.budgetLpa / 100.0);
        return Math.round(p * REVENUE_PER_CONVERSION * budgetFactor * 100.0) / 100.0;
    }

    private List<ConcernDistributionRow> financialConcernDistribution(List<Row> rows) {
        Map<ConcernLevel, Integer> counts = new EnumMap<>(ConcernLevel.class);
        for (ConcernLevel level : ConcernLevel.values()) {
            counts.put(level, 0);
        }
        for (Row r : rows) {
            counts.merge(r.financialConcern, 1, Integer::sum);
        }
        int total = rows.size();
        List<ConcernDistributionRow> out = new ArrayList<>();
        counts.forEach((level, count) -> {
            double share = total == 0 ? 0.0 : Math.round(count * 1000.0 / total) / 10.0;
            out.add(new ConcernDistributionRow(level.name(), count, share));
        });
        return out;
    }

    private List<CounsellorLoadRow> counsellorLoad(List<Row> rows) {
        // index 0 = active (total) students; index 1 = HOT-band students.
        Map<String, int[]> byCounsellor = new LinkedHashMap<>();
        Map<String, String> names = new LinkedHashMap<>();
        for (Row r : rows) {
            String id = r.counsellorId == null ? "unassigned" : r.counsellorId;
            names.putIfAbsent(id, r.counsellorName);
            int[] tally = byCounsellor.computeIfAbsent(id, k -> new int[2]);
            tally[0]++;
            if (r.band == ReadinessBand.HOT) {
                tally[1]++;
            }
        }
        List<CounsellorLoadRow> out = new ArrayList<>();
        byCounsellor.forEach((id, tally) -> out.add(new CounsellorLoadRow(id, names.get(id), tally[0], tally[1])));
        out.sort(Comparator.comparingInt(CounsellorLoadRow::activeStudents).reversed());
        return out;
    }

    private List<DropoffRow> dropoffReasons(List<Row> rows) {
        Map<BlockerType, Integer> counts = new EnumMap<>(BlockerType.class);
        for (Row r : rows) {
            BlockerType b = r.blocker == null ? BlockerType.NONE : r.blocker;
            if (b == BlockerType.NONE) {
                continue; // a non-blocker isn't a drop-off reason
            }
            counts.merge(b, 1, Integer::sum);
        }
        List<DropoffRow> out = new ArrayList<>();
        counts.forEach((b, count) -> out.add(new DropoffRow(b.name(), count)));
        out.sort(Comparator.comparingInt(DropoffRow::count).reversed());
        return out;
    }

    private ExpectedConversion expectedConversion(List<Row> rows) {
        int inScope = rows.size();
        double expectedConversions = rows.stream().mapToDouble(r -> r.readiness / 100.0).sum();
        int count = (int) Math.round(expectedConversions);
        double rate = inScope == 0 ? 0.0 : Math.round(expectedConversions * 1000.0 / inScope) / 10.0;
        double expectedRevenue = Math.round(expectedConversions * REVENUE_PER_CONVERSION * 100.0) / 100.0;
        return new ExpectedConversion(count, rate, expectedRevenue);
    }

    /** Internal flattened decision row. */
    private record Row(String studentId, String studentName, String counsellorId, String counsellorName,
                       int readiness, ReadinessBand band, BlockerType blocker,
                       ConcernLevel financialConcern, double budgetLpa, DecisionSummary summary) {
    }
}
