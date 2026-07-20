package com.stock.demo.service;

import com.stock.demo.model.FrozenParameterPerformanceComparison;
import com.stock.demo.model.ParameterGridSearchResult;
import com.stock.demo.model.ParameterNeighborhoodAnalysisResult;
import com.stock.demo.model.ParameterRobustnessAnalysisPipelineResult;
import com.stock.demo.model.ParameterRobustnessAnalysisResponse;
import com.stock.demo.model.ParameterStabilityAssessmentResult;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ParameterRobustnessAnalysisResponseMapper {

    public ParameterRobustnessAnalysisResponse map(
            ParameterRobustnessAnalysisPipelineResult pipelineResult
    ) {
        if (pipelineResult == null) {
            throw new IllegalArgumentException("Parameter robustness analysis pipeline result must not be null.");
        }

        ParameterGridSearchResult gridSearchResult = pipelineResult.gridSearchResult();
        ParameterStabilityAssessmentResult stabilityResult = pipelineResult.stabilityAssessmentResult();

        List<ParameterRobustnessAnalysisResponse.TopCandidateResponse> topCandidates =
                pipelineResult.performanceComparisonResult().comparisons().stream()
                        .limit(5)
                        .map(this::mapCandidate)
                        .toList();

        ParameterNeighborhoodAnalysisResult neighborhoodResult =
                pipelineResult.neighborhoodAnalysisResult();
        ParameterRobustnessAnalysisResponse.NeighborhoodResponse neighborhood =
                neighborhoodResult.available() ? mapNeighborhood(neighborhoodResult) : null;

        return new ParameterRobustnessAnalysisResponse(
                pipelineResult.available(),
                pipelineResult.unavailableReason(),
                stabilityResult.grade(),
                stabilityResult.assessmentReason(),
                gridSearchResult.testedCombinations(),
                gridSearchResult.inSampleStartDate(),
                gridSearchResult.inSampleEndDate(),
                gridSearchResult.outOfSampleStartDate(),
                gridSearchResult.outOfSampleEndDate(),
                topCandidates,
                neighborhood
        );
    }

    private ParameterRobustnessAnalysisResponse.TopCandidateResponse mapCandidate(
            FrozenParameterPerformanceComparison comparison
    ) {
        return new ParameterRobustnessAnalysisResponse.TopCandidateResponse(
                comparison.rank(),
                comparison.inSampleCandidate().shortPeriod(),
                comparison.inSampleCandidate().longPeriod(),
                comparison.inSampleCandidate().numberOfTrades(),
                comparison.inSampleCandidate().grossTotalReturn(),
                comparison.outOfSampleCandidate().numberOfTrades(),
                comparison.outOfSampleCandidate().grossTotalReturn(),
                comparison.grossTotalReturnChangePercentagePoints(),
                comparison.performanceRetentionPercentage(),
                comparison.retentionUnavailableReason()
        );
    }

    private ParameterRobustnessAnalysisResponse.NeighborhoodResponse mapNeighborhood(
            ParameterNeighborhoodAnalysisResult neighborhoodResult
    ) {
        return new ParameterRobustnessAnalysisResponse.NeighborhoodResponse(
                neighborhoodResult.eligibleNeighborCount(),
                neighborhoodResult.similarNeighborPercentage(),
                neighborhoodResult.isolatedHotspot(),
                neighborhoodResult.medianEligibleNeighborGrossTotalReturn(),
                neighborhoodResult.centerMinusMedianNeighborReturnPercentagePoints()
        );
    }
}
