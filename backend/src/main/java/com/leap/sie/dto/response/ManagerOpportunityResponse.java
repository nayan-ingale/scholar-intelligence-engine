package com.leap.sie.dto.response;

import com.leap.sie.common.enums.BlockerType;
import com.leap.sie.common.enums.ReadinessBand;

import java.util.List;

/**
 * Opportunity-first manager view (LLD §8/§10). Six panels:
 * highest intent, highest revenue opportunity, financial-concern distribution,
 * counsellor load, drop-off reasons, expected conversion.
 */
public record ManagerOpportunityResponse(
        List<DecisionSummary> highestIntent,
        List<RevenueRow> highestRevenueOpportunity,
        List<ConcernDistributionRow> financialConcernDistribution,
        List<CounsellorLoadRow> counsellorLoad,
        List<DropoffRow> dropoffReasons,
        ExpectedConversion expectedConversion
) {

    /** A revenue-opportunity row (student × expected revenue). */
    public record RevenueRow(String studentId, String studentName, double expectedRevenue,
                             ReadinessBand band, BlockerType primaryBlocker) {
    }

    /** Distribution slice of a financial-concern level: label, count, and share (0–100 %). */
    public record ConcernDistributionRow(String concern, int count, double share) {
    }

    /** A counsellor's current load: active students + how many are HOT. */
    public record CounsellorLoadRow(String counsellorId, String counsellorName,
                                    int activeStudents, int hotStudents) {
    }

    /** Aggregated drop-off reason (blocker → count). */
    public record DropoffRow(String reason, int count) {
    }

    /** Headline expected-conversion summary: count of expected conversions, rate (0–100 %), revenue. */
    public record ExpectedConversion(int count, double rate, double expectedRevenue) {
    }
}
