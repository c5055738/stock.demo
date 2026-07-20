package com.stock.demo.model;

import java.util.List;

public record ParameterCandidateRankingResult(
        boolean available,
        String unavailableReason,
        int testedCombinations,
        int minimumCompletedTrades,
        int eligibleCombinations,
        int excludedCombinations,
        List<RankedParameterCandidate> topCandidates
) {

    public ParameterCandidateRankingResult {
        topCandidates = topCandidates == null ? List.of() : List.copyOf(topCandidates);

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
            if (eligibleCombinations == 0 || topCandidates.isEmpty()) {
                throw new IllegalArgumentException("Available ranking results must contain eligible top candidates.");
            }
            if (topCandidates.size() > 5 || topCandidates.size() > eligibleCombinations) {
                throw new IllegalArgumentException("Top candidates must contain at most five eligible combinations.");
            }
            for (int index = 0; index < topCandidates.size(); index++) {
                RankedParameterCandidate rankedCandidate = topCandidates.get(index);
                if (rankedCandidate == null || rankedCandidate.rank() != index + 1) {
                    throw new IllegalArgumentException("Top-candidate ranks must begin at 1 and be consecutive.");
                }
                if (rankedCandidate.candidate().numberOfTrades() < minimumCompletedTrades) {
                    throw new IllegalArgumentException("Every top candidate must satisfy the completed-trade threshold.");
                }
            }
        } else {
            if (unavailableReason == null || unavailableReason.isBlank()) {
                throw new IllegalArgumentException("Unavailable ranking results must include a reason.");
            }
            if (eligibleCombinations != 0 || !topCandidates.isEmpty()) {
                throw new IllegalArgumentException("Unavailable ranking results must not contain eligible candidates.");
            }
        }
    }
}
