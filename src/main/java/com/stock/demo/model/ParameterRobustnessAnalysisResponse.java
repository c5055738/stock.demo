package com.stock.demo.model;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

public record ParameterRobustnessAnalysisResponse(
        boolean available,
        String unavailableReason,
        ParameterStabilityGrade stabilityGrade,
        String assessmentReason,
        int testedCombinations,
        LocalDate inSampleStartDate,
        LocalDate inSampleEndDate,
        LocalDate outOfSampleStartDate,
        LocalDate outOfSampleEndDate,
        List<TopCandidateResponse> topCandidates,
        NeighborhoodResponse neighborhood
) {

    public ParameterRobustnessAnalysisResponse {
        Objects.requireNonNull(topCandidates, "Top candidates must not be null.");
        topCandidates = List.copyOf(topCandidates);
        if (topCandidates.size() > 5) {
            throw new IllegalArgumentException("Top candidates must not contain more than five entries.");
        }

        if (available) {
            if (unavailableReason != null) {
                throw new IllegalArgumentException("Available responses must not have an unavailable reason.");
            }
            if (stabilityGrade == null) {
                throw new IllegalArgumentException("Available responses must include a stability grade.");
            }
            if (assessmentReason == null || assessmentReason.isBlank()) {
                throw new IllegalArgumentException("Available responses must include an assessment reason.");
            }
        } else {
            if (unavailableReason == null || unavailableReason.isBlank()) {
                throw new IllegalArgumentException("Unavailable responses must include a reason.");
            }
            if (stabilityGrade != null || assessmentReason != null) {
                throw new IllegalArgumentException("Unavailable responses must not include stability evidence.");
            }
        }
    }

    public record TopCandidateResponse(
            int rank,
            int shortPeriod,
            int longPeriod,
            int inSampleCompletedTrades,
            double inSampleGrossTotalReturn,
            int outOfSampleCompletedTrades,
            double outOfSampleGrossTotalReturn,
            double grossTotalReturnChangePercentagePoints,
            Double performanceRetentionPercentage,
            String retentionUnavailableReason
    ) {
    }

    public record NeighborhoodResponse(
            int eligibleNeighborCount,
            Double similarNeighborPercentage,
            Boolean isolatedHotspot,
            Double medianEligibleNeighborGrossTotalReturn,
            Double centerMinusMedianNeighborReturnPercentagePoints
    ) {
    }
}
