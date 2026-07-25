package com.stock.demo.model;

public record ParameterRobustnessAnalysisResponse(
        boolean available,
        String unavailableReason,
        int testedCombinations,
        ParameterStabilityGrade stabilityGrade,
        String assessmentReason,
        HistoricalReference historicalReference
) {

    public ParameterRobustnessAnalysisResponse {
        if (testedCombinations < 0) {
            throw new IllegalArgumentException("Tested combinations must not be negative.");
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
            if (historicalReference == null) {
                throw new IllegalArgumentException("Available responses must include a historical reference.");
            }
        } else {
            if (unavailableReason == null || unavailableReason.isBlank()) {
                throw new IllegalArgumentException("Unavailable responses must include a reason.");
            }
            if (stabilityGrade != null || assessmentReason != null || historicalReference != null) {
                throw new IllegalArgumentException("Unavailable responses must not include stability evidence.");
            }
        }
    }

    public record HistoricalReference(
            int shortPeriod,
            int longPeriod,
            double inSampleGrossTotalReturn,
            double outOfSampleGrossTotalReturn,
            double grossTotalReturnChangePercentagePoints
    ) {
    }
}
