package com.stock.demo.service;

import com.stock.demo.model.FrozenParameterPerformanceComparison;
import com.stock.demo.model.ParameterGridSearchResult;
import com.stock.demo.model.ParameterRobustnessAnalysisPipelineResult;
import com.stock.demo.model.ParameterRobustnessAnalysisResponse;
import com.stock.demo.model.ParameterStabilityAssessmentResult;
import org.springframework.stereotype.Service;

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

        FrozenParameterPerformanceComparison comparison =
                pipelineResult.performanceComparisonResult().comparison();
        ParameterRobustnessAnalysisResponse.HistoricalReference historicalReference =
                comparison == null ? null : mapHistoricalReference(comparison);

        return new ParameterRobustnessAnalysisResponse(
                pipelineResult.available(),
                pipelineResult.unavailableReason(),
                gridSearchResult.testedCombinations(),
                stabilityResult.grade(),
                stabilityResult.assessmentReason(),
                historicalReference
        );
    }

    private ParameterRobustnessAnalysisResponse.HistoricalReference mapHistoricalReference(
            FrozenParameterPerformanceComparison comparison
    ) {
        return new ParameterRobustnessAnalysisResponse.HistoricalReference(
                comparison.inSampleCandidate().shortPeriod(),
                comparison.inSampleCandidate().longPeriod(),
                comparison.inSampleCandidate().grossTotalReturn(),
                comparison.outOfSampleCandidate().grossTotalReturn(),
                comparison.grossTotalReturnChangePercentagePoints()
        );
    }
}
