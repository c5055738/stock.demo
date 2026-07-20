package com.stock.demo.service;

import com.stock.demo.model.ParameterCandidateEvaluation;
import com.stock.demo.model.ParameterCandidateRankingResult;
import com.stock.demo.model.ParameterGridSearchResult;
import com.stock.demo.model.RankedParameterCandidate;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Service
public class ParameterCandidateRankingService {

    public static final int MINIMUM_COMPLETED_TRADES = 6;
    public static final int MAXIMUM_TOP_CANDIDATES = 5;
    public static final String NO_ELIGIBLE_PARAMETER_COMBINATIONS = "NO_ELIGIBLE_PARAMETER_COMBINATIONS";

    private static final Comparator<ParameterCandidateEvaluation> RANKING_COMPARATOR =
            Comparator.comparingDouble(ParameterCandidateEvaluation::grossTotalReturn).reversed()
                    .thenComparing(Comparator.comparingDouble(
                            ParameterCandidateEvaluation::maxDrawdown
                    ).reversed())
                    .thenComparingDouble(ParameterCandidateEvaluation::volatility)
                    .thenComparing(Comparator.comparingInt(
                            ParameterCandidateEvaluation::numberOfTrades
                    ).reversed())
                    .thenComparingInt(ParameterCandidateEvaluation::shortPeriod)
                    .thenComparingInt(ParameterCandidateEvaluation::longPeriod);

    public ParameterCandidateRankingResult rank(ParameterGridSearchResult gridSearchResult) {
        if (gridSearchResult == null) {
            throw new IllegalArgumentException("Grid-search result must not be null.");
        }

        int testedCombinations = gridSearchResult.testedCombinations();
        if (!gridSearchResult.available()) {
            return unavailable(
                    gridSearchResult.unavailableReason(),
                    testedCombinations,
                    testedCombinations
            );
        }

        List<ParameterCandidateEvaluation> eligibleCandidates = new ArrayList<>();
        for (ParameterCandidateEvaluation candidate : gridSearchResult.candidates()) {
            if (candidate.numberOfTrades() >= MINIMUM_COMPLETED_TRADES) {
                eligibleCandidates.add(candidate);
            }
        }

        int eligibleCombinations = eligibleCandidates.size();
        int excludedCombinations = testedCombinations - eligibleCombinations;
        if (eligibleCombinations == 0) {
            return unavailable(
                    NO_ELIGIBLE_PARAMETER_COMBINATIONS,
                    testedCombinations,
                    excludedCombinations
            );
        }

        eligibleCandidates.sort(RANKING_COMPARATOR);
        int topCandidateCount = Math.min(MAXIMUM_TOP_CANDIDATES, eligibleCandidates.size());
        List<RankedParameterCandidate> topCandidates = new ArrayList<>(topCandidateCount);
        for (int index = 0; index < topCandidateCount; index++) {
            topCandidates.add(new RankedParameterCandidate(index + 1, eligibleCandidates.get(index)));
        }

        return new ParameterCandidateRankingResult(
                true,
                null,
                testedCombinations,
                MINIMUM_COMPLETED_TRADES,
                eligibleCombinations,
                excludedCombinations,
                topCandidates
        );
    }

    private ParameterCandidateRankingResult unavailable(String reason,
                                                        int testedCombinations,
                                                        int excludedCombinations) {
        return new ParameterCandidateRankingResult(
                false,
                reason,
                testedCombinations,
                MINIMUM_COMPLETED_TRADES,
                0,
                excludedCombinations,
                List.of()
        );
    }
}
