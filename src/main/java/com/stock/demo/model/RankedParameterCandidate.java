package com.stock.demo.model;

public record RankedParameterCandidate(int rank, ParameterCandidateEvaluation candidate) {

    public RankedParameterCandidate {
        if (rank < 1) {
            throw new IllegalArgumentException("Rank must be greater than or equal to 1.");
        }
        if (candidate == null) {
            throw new IllegalArgumentException("Ranked candidate must not be null.");
        }
    }
}
