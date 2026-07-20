package com.stock.demo.model;

public record FrozenParameterOutOfSampleEvaluation(
        int rank,
        ParameterCandidateEvaluation inSampleCandidate,
        ParameterCandidateEvaluation outOfSampleCandidate
) {

    public FrozenParameterOutOfSampleEvaluation {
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
    }
}
