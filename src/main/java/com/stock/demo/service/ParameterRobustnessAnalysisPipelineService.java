package com.stock.demo.service;

import com.stock.demo.model.ParameterCandidateRankingResult;
import com.stock.demo.model.ParameterGridSearchResult;
import com.stock.demo.model.ParameterNeighborhoodAnalysisResult;
import com.stock.demo.model.ParameterOutOfSampleEvaluationResult;
import com.stock.demo.model.ParameterPerformanceComparisonResult;
import com.stock.demo.model.ParameterRobustnessAnalysisPipelineResult;
import com.stock.demo.model.ParameterStabilityAssessmentResult;
import com.stock.demo.model.StockData;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;

@Service
public class ParameterRobustnessAnalysisPipelineService {

    private final SequentialParameterGridSearchService sequentialParameterGridSearchService;
    private final ParameterCandidateRankingService parameterCandidateRankingService;
    private final TopRankedParameterOutOfSampleEvaluationService outOfSampleEvaluationService;
    private final TopRankedParameterPerformanceComparisonService performanceComparisonService;
    private final TopRankedParameterNeighborhoodAnalysisService neighborhoodAnalysisService;
    private final TopRankedParameterStabilityAssessmentService stabilityAssessmentService;

    public ParameterRobustnessAnalysisPipelineService(
            SequentialParameterGridSearchService sequentialParameterGridSearchService,
            ParameterCandidateRankingService parameterCandidateRankingService,
            TopRankedParameterOutOfSampleEvaluationService outOfSampleEvaluationService,
            TopRankedParameterPerformanceComparisonService performanceComparisonService,
            TopRankedParameterNeighborhoodAnalysisService neighborhoodAnalysisService,
            TopRankedParameterStabilityAssessmentService stabilityAssessmentService
    ) {
        this.sequentialParameterGridSearchService = Objects.requireNonNull(
                sequentialParameterGridSearchService,
                "Sequential Parameter Grid Search service must not be null."
        );
        this.parameterCandidateRankingService = Objects.requireNonNull(
                parameterCandidateRankingService,
                "Parameter Candidate Ranking service must not be null."
        );
        this.outOfSampleEvaluationService = Objects.requireNonNull(
                outOfSampleEvaluationService,
                "Top-Ranked Parameter Out-of-Sample Evaluation service must not be null."
        );
        this.performanceComparisonService = Objects.requireNonNull(
                performanceComparisonService,
                "Top-Ranked Parameter Performance Comparison service must not be null."
        );
        this.neighborhoodAnalysisService = Objects.requireNonNull(
                neighborhoodAnalysisService,
                "Top-Ranked Parameter Neighborhood Analysis service must not be null."
        );
        this.stabilityAssessmentService = Objects.requireNonNull(
                stabilityAssessmentService,
                "Top-Ranked Parameter Stability Assessment service must not be null."
        );
    }

    public ParameterRobustnessAnalysisPipelineResult analyze(List<StockData> selectedMarketData) {
        ParameterGridSearchResult gridSearchResult =
                sequentialParameterGridSearchService.search(selectedMarketData);
        ParameterCandidateRankingResult rankingResult =
                parameterCandidateRankingService.rank(gridSearchResult);
        ParameterOutOfSampleEvaluationResult outOfSampleEvaluationResult =
                outOfSampleEvaluationService.evaluate(selectedMarketData, rankingResult);
        ParameterPerformanceComparisonResult performanceComparisonResult =
                performanceComparisonService.compare(outOfSampleEvaluationResult);
        ParameterNeighborhoodAnalysisResult neighborhoodAnalysisResult =
                neighborhoodAnalysisService.analyze(gridSearchResult, performanceComparisonResult);
        ParameterStabilityAssessmentResult stabilityAssessmentResult =
                stabilityAssessmentService.assess(
                        performanceComparisonResult,
                        neighborhoodAnalysisResult
                );

        boolean available = stabilityAssessmentResult.available();
        String unavailableReason = available
                ? null
                : stabilityAssessmentResult.unavailableReason();

        return new ParameterRobustnessAnalysisPipelineResult(
                available,
                unavailableReason,
                gridSearchResult,
                rankingResult,
                outOfSampleEvaluationResult,
                performanceComparisonResult,
                neighborhoodAnalysisResult,
                stabilityAssessmentResult
        );
    }
}
