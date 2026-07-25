package com.stock.demo.model;

public record ParameterPerformanceComparisonResult(
        boolean available,
        String unavailableReason,
        FrozenParameterPerformanceComparison comparison
) {

    public ParameterPerformanceComparisonResult {
        if (available) {
            if (unavailableReason != null) {
                throw new IllegalArgumentException("Available results must not have an unavailable reason.");
            }
            if (comparison == null || comparison.rank() != 1) {
                throw new IllegalArgumentException("Available results must contain the Rank 1 comparison.");
            }
        } else {
            if (unavailableReason == null || unavailableReason.isBlank()) {
                throw new IllegalArgumentException("Unavailable results must include a reason.");
            }
            if (comparison != null) {
                throw new IllegalArgumentException("Unavailable results must not contain comparison evidence.");
            }
        }
    }
}
