package com.stock.demo.model;

import java.time.LocalDate;
import java.util.List;

public record ParameterGridSearchResult(
        boolean available,
        String unavailableReason,
        int testedCombinations,
        int totalMarketDayCount,
        int inSampleMarketDayCount,
        int outOfSampleMarketDayCount,
        int warmUpMarketDayCount,
        int evaluationMarketDayCount,
        LocalDate inSampleStartDate,
        LocalDate inSampleEvaluationStartDate,
        LocalDate inSampleEndDate,
        LocalDate outOfSampleStartDate,
        LocalDate outOfSampleEndDate,
        List<ParameterCandidateEvaluation> candidates
) {

    public ParameterGridSearchResult {
        candidates = candidates == null ? List.of() : List.copyOf(candidates);

        if (testedCombinations < 0
                || totalMarketDayCount < 0
                || inSampleMarketDayCount < 0
                || outOfSampleMarketDayCount < 0
                || warmUpMarketDayCount < 0
                || evaluationMarketDayCount < 0) {
            throw new IllegalArgumentException("Grid-search counts must not be negative.");
        }
        if (totalMarketDayCount != inSampleMarketDayCount + outOfSampleMarketDayCount) {
            throw new IllegalArgumentException("Total market-day count must equal In-Sample plus Out-of-Sample counts.");
        }

        if (available) {
            if (unavailableReason != null) {
                throw new IllegalArgumentException("Available results must not have an unavailable reason.");
            }
            if (testedCombinations != candidates.size()) {
                throw new IllegalArgumentException("Tested-combination count must match candidate count.");
            }
            if (warmUpMarketDayCount != 200) {
                throw new IllegalArgumentException("Available results must use the common 200-market-day warm-up.");
            }
            if (evaluationMarketDayCount != inSampleMarketDayCount - warmUpMarketDayCount) {
                throw new IllegalArgumentException("Evaluation market-day count is inconsistent with the warm-up.");
            }
            if (inSampleStartDate == null
                    || inSampleEvaluationStartDate == null
                    || inSampleEndDate == null
                    || outOfSampleStartDate == null
                    || outOfSampleEndDate == null) {
                throw new IllegalArgumentException("Available results must include all period boundaries.");
            }
        } else {
            if (unavailableReason == null || unavailableReason.isBlank()) {
                throw new IllegalArgumentException("Unavailable results must include a reason.");
            }
            if (testedCombinations != 0 || !candidates.isEmpty()) {
                throw new IllegalArgumentException("Unavailable results must not contain candidate evidence.");
            }
            if (warmUpMarketDayCount != 0 || evaluationMarketDayCount != 0) {
                throw new IllegalArgumentException("Unavailable results must not report an evaluation window.");
            }
            if (inSampleEvaluationStartDate != null) {
                throw new IllegalArgumentException("Unavailable results must not report an evaluation start date.");
            }
        }
    }
}
