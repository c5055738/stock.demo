package com.stock.demo.service;

import com.stock.demo.model.FrozenParameterPerformanceComparison;
import com.stock.demo.model.ParameterCandidateEvaluation;
import com.stock.demo.model.ParameterNeighborhoodAnalysisResult;
import com.stock.demo.model.ParameterPerformanceComparisonResult;
import com.stock.demo.model.ParameterStabilityAssessmentResult;
import com.stock.demo.model.ParameterStabilityGrade;
import org.springframework.stereotype.Service;

@Service
public class TopRankedParameterStabilityAssessmentService {

    public static final String CENTER_EVIDENCE_MISMATCH = "CENTER_EVIDENCE_MISMATCH";

    private static final int MINIMUM_OUT_OF_SAMPLE_TRADES = 6;
    private static final int MINIMUM_ELIGIBLE_NEIGHBORS = 4;
    private static final double FRAGILE_RETENTION_THRESHOLD = 30.0;
    private static final double FRAGILE_SIMILARITY_THRESHOLD = 25.0;
    private static final double MORE_STABLE_RETENTION_THRESHOLD = 70.0;
    private static final double MORE_STABLE_SIMILARITY_THRESHOLD = 60.0;

    public ParameterStabilityAssessmentResult assess(
            ParameterPerformanceComparisonResult comparisonResult,
            ParameterNeighborhoodAnalysisResult neighborhoodAnalysis
    ) {
        if (comparisonResult == null) {
            throw new IllegalArgumentException("Parameter performance comparison result must not be null.");
        }
        if (neighborhoodAnalysis == null) {
            throw new IllegalArgumentException("Parameter neighborhood analysis result must not be null.");
        }
        if (!comparisonResult.available()) {
            return unavailable(comparisonResult.unavailableReason());
        }
        if (!neighborhoodAnalysis.available()) {
            return unavailable(neighborhoodAnalysis.unavailableReason());
        }

        FrozenParameterPerformanceComparison rankOneComparison = comparisonResult.comparisons().get(0);
        ParameterCandidateEvaluation inSampleCandidate = rankOneComparison.inSampleCandidate();
        if (!inSampleCandidate.equals(neighborhoodAnalysis.centerInSampleCandidate())) {
            return unavailable(CENTER_EVIDENCE_MISMATCH);
        }

        double inSampleGrossTotalReturn = inSampleCandidate.grossTotalReturn();
        int outOfSampleTrades = rankOneComparison.outOfSampleCandidate().numberOfTrades();
        double outOfSampleGrossTotalReturn =
                rankOneComparison.outOfSampleCandidate().grossTotalReturn();
        Double performanceRetention = rankOneComparison.performanceRetentionPercentage();
        int eligibleNeighborCount = neighborhoodAnalysis.eligibleNeighborCount();
        Double similarNeighborPercentage = neighborhoodAnalysis.similarNeighborPercentage();
        Boolean isolatedHotspot = neighborhoodAnalysis.isolatedHotspot();

        if (!Double.isFinite(inSampleGrossTotalReturn)
                || !Double.isFinite(outOfSampleGrossTotalReturn)
                || isNonFinite(performanceRetention)
                || isNonFinite(similarNeighborPercentage)) {
            return available(
                    ParameterStabilityGrade.INSUFFICIENT,
                    ParameterStabilityAssessmentResult.NON_FINITE_ASSESSMENT_EVIDENCE,
                    rankOneComparison,
                    neighborhoodAnalysis
            );
        }
        if (inSampleGrossTotalReturn <= 0) {
            return available(
                    ParameterStabilityGrade.INSUFFICIENT,
                    ParameterStabilityAssessmentResult.NON_POSITIVE_IN_SAMPLE_GROSS_RETURN,
                    rankOneComparison,
                    neighborhoodAnalysis
            );
        }
        if (outOfSampleTrades < MINIMUM_OUT_OF_SAMPLE_TRADES) {
            return available(
                    ParameterStabilityGrade.INSUFFICIENT,
                    ParameterStabilityAssessmentResult.INSUFFICIENT_OUT_OF_SAMPLE_TRADES,
                    rankOneComparison,
                    neighborhoodAnalysis
            );
        }
        if (performanceRetention == null) {
            return available(
                    ParameterStabilityGrade.INSUFFICIENT,
                    ParameterStabilityAssessmentResult.PERFORMANCE_RETENTION_UNAVAILABLE,
                    rankOneComparison,
                    neighborhoodAnalysis
            );
        }
        if (eligibleNeighborCount < MINIMUM_ELIGIBLE_NEIGHBORS) {
            return available(
                    ParameterStabilityGrade.INSUFFICIENT,
                    ParameterStabilityAssessmentResult.INSUFFICIENT_ELIGIBLE_NEIGHBORS,
                    rankOneComparison,
                    neighborhoodAnalysis
            );
        }
        if (similarNeighborPercentage == null) {
            return available(
                    ParameterStabilityGrade.INSUFFICIENT,
                    ParameterStabilityAssessmentResult.SIMILAR_NEIGHBOR_PERCENTAGE_UNAVAILABLE,
                    rankOneComparison,
                    neighborhoodAnalysis
            );
        }
        if (isolatedHotspot == null) {
            return available(
                    ParameterStabilityGrade.INSUFFICIENT,
                    ParameterStabilityAssessmentResult.HOTSPOT_ASSESSMENT_UNAVAILABLE,
                    rankOneComparison,
                    neighborhoodAnalysis
            );
        }

        if (isolatedHotspot) {
            return available(
                    ParameterStabilityGrade.FRAGILE,
                    ParameterStabilityAssessmentResult.ISOLATED_HOTSPOT,
                    rankOneComparison,
                    neighborhoodAnalysis
            );
        }
        if (outOfSampleGrossTotalReturn <= 0) {
            return available(
                    ParameterStabilityGrade.FRAGILE,
                    ParameterStabilityAssessmentResult.NON_POSITIVE_OUT_OF_SAMPLE_GROSS_RETURN,
                    rankOneComparison,
                    neighborhoodAnalysis
            );
        }
        if (performanceRetention < FRAGILE_RETENTION_THRESHOLD) {
            return available(
                    ParameterStabilityGrade.FRAGILE,
                    ParameterStabilityAssessmentResult.LOW_PERFORMANCE_RETENTION,
                    rankOneComparison,
                    neighborhoodAnalysis
            );
        }
        if (similarNeighborPercentage < FRAGILE_SIMILARITY_THRESHOLD) {
            return available(
                    ParameterStabilityGrade.FRAGILE,
                    ParameterStabilityAssessmentResult.LOW_SIMILAR_NEIGHBOR_PERCENTAGE,
                    rankOneComparison,
                    neighborhoodAnalysis
            );
        }

        if (outOfSampleGrossTotalReturn > 0
                && performanceRetention >= MORE_STABLE_RETENTION_THRESHOLD
                && similarNeighborPercentage >= MORE_STABLE_SIMILARITY_THRESHOLD
                && !isolatedHotspot) {
            return available(
                    ParameterStabilityGrade.MORE_STABLE,
                    ParameterStabilityAssessmentResult.CONSISTENT_HISTORICAL_STABILITY_EVIDENCE,
                    rankOneComparison,
                    neighborhoodAnalysis
            );
        }

        return available(
                ParameterStabilityGrade.MIXED,
                ParameterStabilityAssessmentResult.MIXED_HISTORICAL_STABILITY_EVIDENCE,
                rankOneComparison,
                neighborhoodAnalysis
        );
    }

    private static boolean isNonFinite(Double value) {
        return value != null && !Double.isFinite(value);
    }

    private static ParameterStabilityAssessmentResult available(
            ParameterStabilityGrade grade,
            String assessmentReason,
            FrozenParameterPerformanceComparison rankOneComparison,
            ParameterNeighborhoodAnalysisResult neighborhoodAnalysis
    ) {
        return new ParameterStabilityAssessmentResult(
                true,
                null,
                grade,
                assessmentReason,
                rankOneComparison,
                neighborhoodAnalysis
        );
    }

    private static ParameterStabilityAssessmentResult unavailable(String reason) {
        return new ParameterStabilityAssessmentResult(false, reason, null, null, null, null);
    }
}
