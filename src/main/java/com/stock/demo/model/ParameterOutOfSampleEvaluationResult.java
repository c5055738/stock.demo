package com.stock.demo.model;

import java.time.LocalDate;
import java.util.List;

public record ParameterOutOfSampleEvaluationResult(
        boolean available,
        String unavailableReason,
        int evaluatedCandidates,
        int warmUpMarketDayCount,
        int outOfSampleMarketDayCount,
        LocalDate outOfSampleStartDate,
        LocalDate outOfSampleEndDate,
        List<FrozenParameterOutOfSampleEvaluation> evaluations
) {

    public ParameterOutOfSampleEvaluationResult {
        evaluations = evaluations == null ? List.of() : List.copyOf(evaluations);

        if (evaluatedCandidates < 0 || warmUpMarketDayCount < 0 || outOfSampleMarketDayCount < 0) {
            throw new IllegalArgumentException("Out-of-Sample evaluation counts must not be negative.");
        }

        if (available) {
            if (unavailableReason != null) {
                throw new IllegalArgumentException("Available results must not have an unavailable reason.");
            }
            if (evaluatedCandidates != evaluations.size()
                    || evaluatedCandidates < 1
                    || evaluatedCandidates > 5) {
                throw new IllegalArgumentException("Available results must contain between one and five evaluations.");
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
            for (int index = 0; index < evaluations.size(); index++) {
                FrozenParameterOutOfSampleEvaluation evaluation = evaluations.get(index);
                if (evaluation == null || evaluation.rank() != index + 1) {
                    throw new IllegalArgumentException("Evaluation ranks must begin at 1 and be consecutive.");
                }
            }
        } else {
            if (unavailableReason == null || unavailableReason.isBlank()) {
                throw new IllegalArgumentException("Unavailable results must include a reason.");
            }
            if (evaluatedCandidates != 0
                    || warmUpMarketDayCount != 0
                    || outOfSampleMarketDayCount != 0
                    || !evaluations.isEmpty()) {
                throw new IllegalArgumentException("Unavailable results must not contain evaluation evidence.");
            }
            if (outOfSampleStartDate != null || outOfSampleEndDate != null) {
                throw new IllegalArgumentException("Unavailable results must not include Out-of-Sample boundaries.");
            }
        }
    }
}
