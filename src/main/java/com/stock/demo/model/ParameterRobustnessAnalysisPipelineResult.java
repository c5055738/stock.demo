package com.stock.demo.model;

public record ParameterRobustnessAnalysisPipelineResult(
        boolean available,
        String unavailableReason,
        ParameterGridSearchResult gridSearchResult,
        ParameterCandidateRankingResult rankingResult,
        ParameterOutOfSampleEvaluationResult outOfSampleEvaluationResult,
        ParameterPerformanceComparisonResult performanceComparisonResult,
        ParameterNeighborhoodAnalysisResult neighborhoodAnalysisResult,
        ParameterStabilityAssessmentResult stabilityAssessmentResult
) {

    public ParameterRobustnessAnalysisPipelineResult {
        requireStageResult(gridSearchResult, "Grid Search");
        requireStageResult(rankingResult, "ranking");
        requireStageResult(outOfSampleEvaluationResult, "Out-of-Sample evaluation");
        requireStageResult(performanceComparisonResult, "performance comparison");
        requireStageResult(neighborhoodAnalysisResult, "neighborhood analysis");
        requireStageResult(stabilityAssessmentResult, "stability assessment");

        if (available != stabilityAssessmentResult.available()) {
            throw new IllegalArgumentException(
                    "Pipeline availability must match the stability-assessment result."
            );
        }
        if (available) {
            if (unavailableReason != null || stabilityAssessmentResult.unavailableReason() != null) {
                throw new IllegalArgumentException("Available pipeline results must not have an unavailable reason.");
            }
        } else {
            if (unavailableReason == null || unavailableReason.isBlank()) {
                throw new IllegalArgumentException("Unavailable pipeline results must include a reason.");
            }
            if (!unavailableReason.equals(stabilityAssessmentResult.unavailableReason())) {
                throw new IllegalArgumentException(
                        "Pipeline unavailable reason must match the stability-assessment result."
                );
            }
        }
    }

    private static void requireStageResult(Object result, String stageName) {
        if (result == null) {
            throw new IllegalArgumentException(stageName + " result must not be null.");
        }
    }
}
