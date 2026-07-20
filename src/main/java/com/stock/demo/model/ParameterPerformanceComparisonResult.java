package com.stock.demo.model;

import java.util.List;

public record ParameterPerformanceComparisonResult(
        boolean available,
        String unavailableReason,
        int comparedCandidates,
        List<FrozenParameterPerformanceComparison> comparisons
) {

    public ParameterPerformanceComparisonResult {
        comparisons = comparisons == null ? List.of() : List.copyOf(comparisons);

        if (comparedCandidates < 0) {
            throw new IllegalArgumentException("Compared-candidate count must not be negative.");
        }

        if (available) {
            if (unavailableReason != null) {
                throw new IllegalArgumentException("Available results must not have an unavailable reason.");
            }
            if (comparedCandidates != comparisons.size()
                    || comparedCandidates < 1
                    || comparedCandidates > 5) {
                throw new IllegalArgumentException("Available results must contain between one and five comparisons.");
            }
            for (int index = 0; index < comparisons.size(); index++) {
                FrozenParameterPerformanceComparison comparison = comparisons.get(index);
                if (comparison == null || comparison.rank() != index + 1) {
                    throw new IllegalArgumentException("Comparison ranks must begin at 1 and be consecutive.");
                }
            }
        } else {
            if (unavailableReason == null || unavailableReason.isBlank()) {
                throw new IllegalArgumentException("Unavailable results must include a reason.");
            }
            if (comparedCandidates != 0 || !comparisons.isEmpty()) {
                throw new IllegalArgumentException("Unavailable results must not contain comparison evidence.");
            }
        }
    }
}
