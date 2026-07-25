package com.stock.demo.model;

public record ParameterCandidateRankingResult(
        boolean available,
        String unavailableReason,
        int testedCombinations,
        int minimumCompletedTrades,
        int eligibleCombinations,
        int excludedCombinations,
        RankedParameterCandidate topRankedCandidate
) {

    public ParameterCandidateRankingResult {
        if (testedCombinations < 0 || eligibleCombinations < 0 || excludedCombinations < 0) {
            throw new IllegalArgumentException("Ranking counts must not be negative.");
        }
        if (minimumCompletedTrades != 6) {
            throw new IllegalArgumentException("Minimum completed trades must be 6.");
        }
        if (testedCombinations != eligibleCombinations + excludedCombinations) {
            throw new IllegalArgumentException("Tested combinations must equal eligible plus excluded combinations.");
        }

        if (available) {
            if (unavailableReason != null) {
                throw new IllegalArgumentException("Available ranking results must not have an unavailable reason.");
            }
            if (eligibleCombinations == 0 || topRankedCandidate == null) {
                throw new IllegalArgumentException("Available ranking results must contain a top-ranked candidate.");
            }
            if (topRankedCandidate.rank() != 1) {
                throw new IllegalArgumentException("The top-ranked candidate must have rank 1.");
            }
            if (topRankedCandidate.candidate().numberOfTrades() < minimumCompletedTrades) {
                throw new IllegalArgumentException("The top-ranked candidate must satisfy the completed-trade threshold.");
            }
        } else {
            if (unavailableReason == null || unavailableReason.isBlank()) {
                throw new IllegalArgumentException("Unavailable ranking results must include a reason.");
            }
            if (eligibleCombinations != 0 || topRankedCandidate != null) {
                throw new IllegalArgumentException("Unavailable ranking results must not contain eligible candidates.");
            }
        }
    }
}
