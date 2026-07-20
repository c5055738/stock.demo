package com.stock.demo.model;

public record FrozenParameterPerformanceComparison(
        int rank,
        ParameterCandidateEvaluation inSampleCandidate,
        ParameterCandidateEvaluation outOfSampleCandidate,
        double grossTotalReturnChangePercentagePoints,
        Double performanceRetentionPercentage,
        String retentionUnavailableReason
) {

    public static final String NON_POSITIVE_IN_SAMPLE_GROSS_RETURN =
            "NON_POSITIVE_IN_SAMPLE_GROSS_RETURN";

    public FrozenParameterPerformanceComparison {
        if (rank < 1) {
            throw new IllegalArgumentException("Rank must be greater than or equal to 1.");
        }
        if (inSampleCandidate == null) {
            throw new IllegalArgumentException("In-Sample candidate must not be null.");
        }
        if (outOfSampleCandidate == null) {
            throw new IllegalArgumentException("Out-of-Sample candidate must not be null.");
        }
        if (inSampleCandidate.shortPeriod() != outOfSampleCandidate.shortPeriod()
                || inSampleCandidate.longPeriod() != outOfSampleCandidate.longPeriod()) {
            throw new IllegalArgumentException("In-Sample and Out-of-Sample parameter periods must match.");
        }
        if (!Double.isFinite(grossTotalReturnChangePercentagePoints)) {
            throw new IllegalArgumentException("Gross Total Return change must be finite.");
        }

        if (inSampleCandidate.grossTotalReturn() > 0) {
            if (performanceRetentionPercentage == null
                    || !Double.isFinite(performanceRetentionPercentage)) {
                throw new IllegalArgumentException("Positive In-Sample return requires finite retention.");
            }
            if (retentionUnavailableReason != null) {
                throw new IllegalArgumentException("Available retention must not have an unavailable reason.");
            }
        } else {
            if (performanceRetentionPercentage != null) {
                throw new IllegalArgumentException("Non-positive In-Sample return requires null retention.");
            }
            if (!NON_POSITIVE_IN_SAMPLE_GROSS_RETURN.equals(retentionUnavailableReason)) {
                throw new IllegalArgumentException(
                        "Non-positive In-Sample return requires the defined unavailable reason."
                );
            }
        }
    }
}
