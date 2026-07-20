package com.stock.demo.model;

import java.util.Set;

public record ParameterStabilityAssessmentResult(
        boolean available,
        String unavailableReason,
        ParameterStabilityGrade grade,
        String assessmentReason,
        FrozenParameterPerformanceComparison rankOneComparison,
        ParameterNeighborhoodAnalysisResult neighborhoodAnalysis
) {

    public static final String NON_FINITE_ASSESSMENT_EVIDENCE =
            "NON_FINITE_ASSESSMENT_EVIDENCE";
    public static final String NON_POSITIVE_IN_SAMPLE_GROSS_RETURN =
            "NON_POSITIVE_IN_SAMPLE_GROSS_RETURN";
    public static final String INSUFFICIENT_OUT_OF_SAMPLE_TRADES =
            "INSUFFICIENT_OUT_OF_SAMPLE_TRADES";
    public static final String PERFORMANCE_RETENTION_UNAVAILABLE =
            "PERFORMANCE_RETENTION_UNAVAILABLE";
    public static final String INSUFFICIENT_ELIGIBLE_NEIGHBORS =
            "INSUFFICIENT_ELIGIBLE_NEIGHBORS";
    public static final String SIMILAR_NEIGHBOR_PERCENTAGE_UNAVAILABLE =
            "SIMILAR_NEIGHBOR_PERCENTAGE_UNAVAILABLE";
    public static final String HOTSPOT_ASSESSMENT_UNAVAILABLE =
            "HOTSPOT_ASSESSMENT_UNAVAILABLE";

    public static final String ISOLATED_HOTSPOT = "ISOLATED_HOTSPOT";
    public static final String NON_POSITIVE_OUT_OF_SAMPLE_GROSS_RETURN =
            "NON_POSITIVE_OUT_OF_SAMPLE_GROSS_RETURN";
    public static final String LOW_PERFORMANCE_RETENTION =
            "LOW_PERFORMANCE_RETENTION";
    public static final String LOW_SIMILAR_NEIGHBOR_PERCENTAGE =
            "LOW_SIMILAR_NEIGHBOR_PERCENTAGE";

    public static final String CONSISTENT_HISTORICAL_STABILITY_EVIDENCE =
            "CONSISTENT_HISTORICAL_STABILITY_EVIDENCE";
    public static final String MIXED_HISTORICAL_STABILITY_EVIDENCE =
            "MIXED_HISTORICAL_STABILITY_EVIDENCE";

    private static final Set<String> INSUFFICIENT_REASONS = Set.of(
            NON_FINITE_ASSESSMENT_EVIDENCE,
            NON_POSITIVE_IN_SAMPLE_GROSS_RETURN,
            INSUFFICIENT_OUT_OF_SAMPLE_TRADES,
            PERFORMANCE_RETENTION_UNAVAILABLE,
            INSUFFICIENT_ELIGIBLE_NEIGHBORS,
            SIMILAR_NEIGHBOR_PERCENTAGE_UNAVAILABLE,
            HOTSPOT_ASSESSMENT_UNAVAILABLE
    );
    private static final Set<String> FRAGILE_REASONS = Set.of(
            ISOLATED_HOTSPOT,
            NON_POSITIVE_OUT_OF_SAMPLE_GROSS_RETURN,
            LOW_PERFORMANCE_RETENTION,
            LOW_SIMILAR_NEIGHBOR_PERCENTAGE
    );

    public ParameterStabilityAssessmentResult {
        if (available) {
            validateAvailable(
                    unavailableReason,
                    grade,
                    assessmentReason,
                    rankOneComparison,
                    neighborhoodAnalysis
            );
        } else {
            validateUnavailable(
                    unavailableReason,
                    grade,
                    assessmentReason,
                    rankOneComparison,
                    neighborhoodAnalysis
            );
        }
    }

    private static void validateAvailable(String unavailableReason,
                                          ParameterStabilityGrade grade,
                                          String assessmentReason,
                                          FrozenParameterPerformanceComparison rankOneComparison,
                                          ParameterNeighborhoodAnalysisResult neighborhoodAnalysis) {
        if (unavailableReason != null) {
            throw new IllegalArgumentException("Available results must not have an unavailable reason.");
        }
        if (grade == null) {
            throw new IllegalArgumentException("Available results must include a stability grade.");
        }
        if (assessmentReason == null || assessmentReason.isBlank()) {
            throw new IllegalArgumentException("Available results must include an assessment reason.");
        }
        if (rankOneComparison == null || rankOneComparison.rank() != 1) {
            throw new IllegalArgumentException("Available results must include the Rank 1 comparison.");
        }
        if (neighborhoodAnalysis == null || !neighborhoodAnalysis.available()) {
            throw new IllegalArgumentException("Available results require available neighborhood analysis.");
        }
        if (!rankOneComparison.inSampleCandidate()
                .equals(neighborhoodAnalysis.centerInSampleCandidate())) {
            throw new IllegalArgumentException("Available source evidence must represent the same center candidate.");
        }
        if (!isReasonPermitted(grade, assessmentReason)) {
            throw new IllegalArgumentException("Assessment reason is incompatible with the stability grade.");
        }
    }

    private static void validateUnavailable(String unavailableReason,
                                            ParameterStabilityGrade grade,
                                            String assessmentReason,
                                            FrozenParameterPerformanceComparison rankOneComparison,
                                            ParameterNeighborhoodAnalysisResult neighborhoodAnalysis) {
        if (unavailableReason == null || unavailableReason.isBlank()) {
            throw new IllegalArgumentException("Unavailable results must include a reason.");
        }
        if (grade != null
                || assessmentReason != null
                || rankOneComparison != null
                || neighborhoodAnalysis != null) {
            throw new IllegalArgumentException("Unavailable results must not contain stability evidence.");
        }
    }

    private static boolean isReasonPermitted(ParameterStabilityGrade grade, String reason) {
        return switch (grade) {
            case INSUFFICIENT -> INSUFFICIENT_REASONS.contains(reason);
            case FRAGILE -> FRAGILE_REASONS.contains(reason);
            case MORE_STABLE -> CONSISTENT_HISTORICAL_STABILITY_EVIDENCE.equals(reason);
            case MIXED -> MIXED_HISTORICAL_STABILITY_EVIDENCE.equals(reason);
        };
    }
}
