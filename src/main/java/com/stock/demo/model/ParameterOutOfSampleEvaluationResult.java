package com.stock.demo.model;

import java.time.LocalDate;
public record ParameterOutOfSampleEvaluationResult(
        boolean available,
        String unavailableReason,
        int warmUpMarketDayCount,
        int outOfSampleMarketDayCount,
        LocalDate outOfSampleStartDate,
        LocalDate outOfSampleEndDate,
        FrozenParameterOutOfSampleEvaluation evaluation
) {

    public ParameterOutOfSampleEvaluationResult {
        if (warmUpMarketDayCount < 0 || outOfSampleMarketDayCount < 0) {
            throw new IllegalArgumentException("Out-of-Sample evaluation counts must not be negative.");
        }

        if (available) {
            if (unavailableReason != null) {
                throw new IllegalArgumentException("Available results must not have an unavailable reason.");
            }
            if (evaluation == null || evaluation.rank() != 1) {
                throw new IllegalArgumentException("Available results must contain the Rank 1 evaluation.");
            }
            if (warmUpMarketDayCount != 200) {
                throw new IllegalArgumentException("Available results must use exactly 200 warm-up market days.");
            }
            if (outOfSampleMarketDayCount == 0) {
                throw new IllegalArgumentException("Available results must contain Out-of-Sample market days.");
            }
            if (outOfSampleStartDate == null || outOfSampleEndDate == null) {
                throw new IllegalArgumentException("Available results must include Out-of-Sample date boundaries.");
            }
            if (outOfSampleStartDate.isAfter(outOfSampleEndDate)) {
                throw new IllegalArgumentException("Out-of-Sample start date must not be after end date.");
            }
        } else {
            if (unavailableReason == null || unavailableReason.isBlank()) {
                throw new IllegalArgumentException("Unavailable results must include a reason.");
            }
            if (warmUpMarketDayCount != 0
                    || outOfSampleMarketDayCount != 0
                    || evaluation != null) {
                throw new IllegalArgumentException("Unavailable results must not contain evaluation evidence.");
            }
            if (outOfSampleStartDate != null || outOfSampleEndDate != null) {
                throw new IllegalArgumentException("Unavailable results must not include Out-of-Sample boundaries.");
            }
        }
    }
}
