package com.stock.demo.service;

import com.stock.demo.model.FrozenParameterPerformanceComparison;
import com.stock.demo.model.ParameterCandidateEvaluation;
import com.stock.demo.model.ParameterGridSearchResult;
import com.stock.demo.model.ParameterNeighborEvidence;
import com.stock.demo.model.ParameterNeighborhoodAnalysisResult;
import com.stock.demo.model.ParameterPerformanceComparisonResult;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Service
public class TopRankedParameterNeighborhoodAnalysisService {

    public static final String CENTER_PARAMETER_NOT_FOUND_IN_GRID_SEARCH =
            "CENTER_PARAMETER_NOT_FOUND_IN_GRID_SEARCH";
    public static final String NON_FINITE_CENTER_IN_SAMPLE_GROSS_RETURN =
            "NON_FINITE_CENTER_IN_SAMPLE_GROSS_RETURN";
    public static final String NON_FINITE_NEIGHBOR_IN_SAMPLE_GROSS_RETURN =
            "NON_FINITE_NEIGHBOR_IN_SAMPLE_GROSS_RETURN";

    public ParameterNeighborhoodAnalysisResult analyze(
            ParameterGridSearchResult gridSearchResult,
            ParameterPerformanceComparisonResult comparisonResult) {
        if (gridSearchResult == null) {
            throw new IllegalArgumentException("Parameter Grid Search result must not be null.");
        }
        if (comparisonResult == null) {
            throw new IllegalArgumentException("Parameter performance comparison result must not be null.");
        }
        if (!comparisonResult.available()) {
            return unavailable(comparisonResult.unavailableReason());
        }
        if (!gridSearchResult.available()) {
            return unavailable(gridSearchResult.unavailableReason());
        }

        FrozenParameterPerformanceComparison rankOneComparison = comparisonResult.comparisons().get(0);
        ParameterCandidateEvaluation centerCandidate = rankOneComparison.inSampleCandidate();
        double centerGrossTotalReturn = centerCandidate.grossTotalReturn();
        if (!Double.isFinite(centerGrossTotalReturn)) {
            return unavailable(NON_FINITE_CENTER_IN_SAMPLE_GROSS_RETURN);
        }

        boolean centerFound = false;
        for (ParameterCandidateEvaluation candidate : gridSearchResult.candidates()) {
            if (samePeriods(candidate, centerCandidate)) {
                centerFound = true;
                break;
            }
        }
        if (!centerFound) {
            return unavailable(CENTER_PARAMETER_NOT_FOUND_IN_GRID_SEARCH);
        }

        List<ParameterNeighborEvidence> neighbors = new ArrayList<>();
        List<Double> eligibleReturns = new ArrayList<>();
        int similarNeighborCount = 0;
        double similarityThreshold = centerGrossTotalReturn * 0.80;

        for (ParameterCandidateEvaluation candidate : gridSearchResult.candidates()) {
            int shortDistance = Math.abs(candidate.shortPeriod() - centerCandidate.shortPeriod());
            int longDistance = Math.abs(candidate.longPeriod() - centerCandidate.longPeriod());
            if (shortDistance > 2 || longDistance > 2 || (shortDistance == 0 && longDistance == 0)) {
                continue;
            }
            if (!Double.isFinite(candidate.grossTotalReturn())) {
                return unavailable(NON_FINITE_NEIGHBOR_IN_SAMPLE_GROSS_RETURN);
            }

            boolean eligible = candidate.numberOfTrades() >= 6;
            boolean similar = centerGrossTotalReturn > 0
                    && eligible
                    && candidate.grossTotalReturn() > 0
                    && candidate.grossTotalReturn() >= similarityThreshold;
            neighbors.add(new ParameterNeighborEvidence(
                    candidate,
                    shortDistance,
                    longDistance,
                    eligible,
                    similar
            ));
            if (eligible) {
                eligibleReturns.add(candidate.grossTotalReturn());
            }
            if (similar) {
                similarNeighborCount++;
            }
        }

        int eligibleNeighborCount = eligibleReturns.size();
        Double similarNeighborPercentage = centerGrossTotalReturn > 0 && eligibleNeighborCount > 0
                ? (double) similarNeighborCount / eligibleNeighborCount * 100.0
                : null;
        Double median = calculateMedian(eligibleReturns);
        Double centerMinusMedianGap = median == null ? null : centerGrossTotalReturn - median;
        if (centerMinusMedianGap != null && !Double.isFinite(centerMinusMedianGap)) {
            throw new IllegalArgumentException("Center-minus-median return gap must be finite.");
        }

        Boolean isolatedHotspot = null;
        String hotspotUnavailableReason;
        if (centerGrossTotalReturn <= 0) {
            hotspotUnavailableReason =
                    ParameterNeighborhoodAnalysisResult.NON_POSITIVE_CENTER_IN_SAMPLE_GROSS_RETURN;
        } else if (eligibleNeighborCount == 0) {
            hotspotUnavailableReason = ParameterNeighborhoodAnalysisResult.NO_ELIGIBLE_NEIGHBORS;
        } else if (eligibleNeighborCount < 4) {
            hotspotUnavailableReason = ParameterNeighborhoodAnalysisResult.INSUFFICIENT_ELIGIBLE_NEIGHBORS;
        } else {
            hotspotUnavailableReason = null;
            isolatedHotspot = similarNeighborPercentage < 25.0 && centerMinusMedianGap >= 10.0;
        }

        return new ParameterNeighborhoodAnalysisResult(
                true,
                null,
                centerCandidate,
                neighbors.size(),
                eligibleNeighborCount,
                similarNeighborCount,
                similarNeighborPercentage,
                median,
                centerMinusMedianGap,
                isolatedHotspot,
                hotspotUnavailableReason,
                neighbors
        );
    }

    private boolean samePeriods(ParameterCandidateEvaluation first, ParameterCandidateEvaluation second) {
        return first.shortPeriod() == second.shortPeriod()
                && first.longPeriod() == second.longPeriod();
    }

    private Double calculateMedian(List<Double> eligibleReturns) {
        if (eligibleReturns.isEmpty()) {
            return null;
        }
        List<Double> sortedReturns = new ArrayList<>(eligibleReturns);
        Collections.sort(sortedReturns);
        int middle = sortedReturns.size() / 2;
        if (sortedReturns.size() % 2 == 1) {
            return sortedReturns.get(middle);
        }
        return sortedReturns.get(middle - 1) / 2.0 + sortedReturns.get(middle) / 2.0;
    }

    private ParameterNeighborhoodAnalysisResult unavailable(String reason) {
        return new ParameterNeighborhoodAnalysisResult(
                false,
                reason,
                null,
                0,
                0,
                0,
                null,
                null,
                null,
                null,
                null,
                List.of()
        );
    }
}
