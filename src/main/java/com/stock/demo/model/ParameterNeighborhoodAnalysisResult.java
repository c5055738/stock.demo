package com.stock.demo.model;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

public record ParameterNeighborhoodAnalysisResult(
        boolean available,
        String unavailableReason,
        ParameterCandidateEvaluation centerInSampleCandidate,
        int neighborCandidateCount,
        int eligibleNeighborCount,
        int similarNeighborCount,
        Double similarNeighborPercentage,
        Double medianEligibleNeighborGrossTotalReturn,
        Double centerMinusMedianNeighborReturnPercentagePoints,
        Boolean isolatedHotspot,
        String hotspotUnavailableReason,
        List<ParameterNeighborEvidence> neighbors
) {

    public static final String NON_POSITIVE_CENTER_IN_SAMPLE_GROSS_RETURN =
            "NON_POSITIVE_CENTER_IN_SAMPLE_GROSS_RETURN";
    public static final String NO_ELIGIBLE_NEIGHBORS = "NO_ELIGIBLE_NEIGHBORS";
    public static final String INSUFFICIENT_ELIGIBLE_NEIGHBORS = "INSUFFICIENT_ELIGIBLE_NEIGHBORS";

    public ParameterNeighborhoodAnalysisResult {
        neighbors = neighbors == null ? List.of() : List.copyOf(neighbors);

        if (neighborCandidateCount < 0 || eligibleNeighborCount < 0 || similarNeighborCount < 0) {
            throw new IllegalArgumentException("Neighborhood counts must not be negative.");
        }

        if (!available) {
            validateUnavailable(
                    unavailableReason,
                    centerInSampleCandidate,
                    neighborCandidateCount,
                    eligibleNeighborCount,
                    similarNeighborCount,
                    similarNeighborPercentage,
                    medianEligibleNeighborGrossTotalReturn,
                    centerMinusMedianNeighborReturnPercentagePoints,
                    isolatedHotspot,
                    hotspotUnavailableReason,
                    neighbors
            );
        } else {
            validateAvailable(
                    unavailableReason,
                    centerInSampleCandidate,
                    neighborCandidateCount,
                    eligibleNeighborCount,
                    similarNeighborCount,
                    similarNeighborPercentage,
                    medianEligibleNeighborGrossTotalReturn,
                    centerMinusMedianNeighborReturnPercentagePoints,
                    isolatedHotspot,
                    hotspotUnavailableReason,
                    neighbors
            );
        }
    }

    private static void validateUnavailable(String unavailableReason,
                                            ParameterCandidateEvaluation center,
                                            int neighborCount,
                                            int eligibleCount,
                                            int similarCount,
                                            Double similarPercentage,
                                            Double median,
                                            Double gap,
                                            Boolean isolatedHotspot,
                                            String hotspotReason,
                                            List<ParameterNeighborEvidence> neighbors) {
        if (unavailableReason == null || unavailableReason.isBlank()) {
            throw new IllegalArgumentException("Unavailable results must include a reason.");
        }
        if (center != null
                || neighborCount != 0
                || eligibleCount != 0
                || similarCount != 0
                || similarPercentage != null
                || median != null
                || gap != null
                || isolatedHotspot != null
                || hotspotReason != null
                || !neighbors.isEmpty()) {
            throw new IllegalArgumentException("Unavailable results must not contain neighborhood evidence.");
        }
    }

    private static void validateAvailable(String unavailableReason,
                                          ParameterCandidateEvaluation center,
                                          int neighborCount,
                                          int eligibleCount,
                                          int similarCount,
                                          Double similarPercentage,
                                          Double median,
                                          Double gap,
                                          Boolean isolatedHotspot,
                                          String hotspotReason,
                                          List<ParameterNeighborEvidence> neighbors) {
        if (unavailableReason != null) {
            throw new IllegalArgumentException("Available results must not have an unavailable reason.");
        }
        if (center == null) {
            throw new IllegalArgumentException("Available results must include the center candidate.");
        }
        if (neighborCount != neighbors.size() || neighborCount > 24) {
            throw new IllegalArgumentException("Neighbor count must match at most 24 evidence records.");
        }

        int actualEligibleCount = 0;
        int actualSimilarCount = 0;
        Set<String> parameterPairs = new HashSet<>();
        for (ParameterNeighborEvidence evidence : neighbors) {
            if (evidence == null) {
                throw new IllegalArgumentException("Neighbor evidence must not be null.");
            }
            int expectedShortDistance = Math.abs(evidence.candidate().shortPeriod() - center.shortPeriod());
            int expectedLongDistance = Math.abs(evidence.candidate().longPeriod() - center.longPeriod());
            if (expectedShortDistance == 0 && expectedLongDistance == 0) {
                throw new IllegalArgumentException("Neighbor evidence must not contain the center pair.");
            }
            if (expectedShortDistance > 2
                    || expectedLongDistance > 2
                    || evidence.shortPeriodDistance() != expectedShortDistance
                    || evidence.longPeriodDistance() != expectedLongDistance) {
                throw new IllegalArgumentException("Neighbor evidence must match the center's ±2 neighborhood.");
            }
            String pair = evidence.candidate().shortPeriod() + "/" + evidence.candidate().longPeriod();
            if (!parameterPairs.add(pair)) {
                throw new IllegalArgumentException("Neighbor evidence must not contain duplicate parameter pairs.");
            }
            if (evidence.eligible()) {
                actualEligibleCount++;
            }
            if (evidence.similar()) {
                actualSimilarCount++;
            }
        }
        if (eligibleCount != actualEligibleCount
                || similarCount != actualSimilarCount
                || similarCount > eligibleCount) {
            throw new IllegalArgumentException("Eligible and similar counts must match neighbor evidence.");
        }

        validateMedianAndGap(center, eligibleCount, median, gap);
        validateSimilarity(center, eligibleCount, similarCount, similarPercentage);
        validateHotspot(center, eligibleCount, similarPercentage, gap, isolatedHotspot, hotspotReason);
    }

    private static void validateMedianAndGap(ParameterCandidateEvaluation center,
                                             int eligibleCount,
                                             Double median,
                                             Double gap) {
        if (eligibleCount == 0) {
            if (median != null || gap != null) {
                throw new IllegalArgumentException("No eligible neighbors requires null median and gap.");
            }
            return;
        }
        if (median == null || !Double.isFinite(median) || gap == null || !Double.isFinite(gap)) {
            throw new IllegalArgumentException("Eligible neighbors require finite median and gap values.");
        }
        if (Double.compare(gap, center.grossTotalReturn() - median) != 0) {
            throw new IllegalArgumentException("Center-minus-median gap is inconsistent.");
        }
    }

    private static void validateSimilarity(ParameterCandidateEvaluation center,
                                           int eligibleCount,
                                           int similarCount,
                                           Double similarPercentage) {
        if (center.grossTotalReturn() <= 0 || eligibleCount == 0) {
            if (similarCount != 0 || similarPercentage != null) {
                throw new IllegalArgumentException("Unavailable similarity requires zero similar neighbors.");
            }
            return;
        }
        double expectedPercentage = (double) similarCount / eligibleCount * 100.0;
        if (similarPercentage == null
                || !Double.isFinite(similarPercentage)
                || similarPercentage < 0
                || similarPercentage > 100
                || Double.compare(similarPercentage, expectedPercentage) != 0) {
            throw new IllegalArgumentException("Similar-neighbor percentage is inconsistent.");
        }
    }

    private static void validateHotspot(ParameterCandidateEvaluation center,
                                        int eligibleCount,
                                        Double similarPercentage,
                                        Double gap,
                                        Boolean isolatedHotspot,
                                        String hotspotReason) {
        if (center.grossTotalReturn() <= 0) {
            requireUnavailableHotspot(
                    isolatedHotspot,
                    hotspotReason,
                    NON_POSITIVE_CENTER_IN_SAMPLE_GROSS_RETURN
            );
        } else if (eligibleCount == 0) {
            requireUnavailableHotspot(isolatedHotspot, hotspotReason, NO_ELIGIBLE_NEIGHBORS);
        } else if (eligibleCount < 4) {
            requireUnavailableHotspot(isolatedHotspot, hotspotReason, INSUFFICIENT_ELIGIBLE_NEIGHBORS);
        } else {
            if (isolatedHotspot == null || hotspotReason != null) {
                throw new IllegalArgumentException("Sufficient neighborhood evidence requires hotspot assessment.");
            }
            boolean expectedHotspot = similarPercentage < 25.0 && gap >= 10.0;
            if (isolatedHotspot != expectedHotspot) {
                throw new IllegalArgumentException("Isolated-hotspot value is inconsistent with its thresholds.");
            }
        }
    }

    private static void requireUnavailableHotspot(Boolean isolatedHotspot,
                                                  String actualReason,
                                                  String expectedReason) {
        if (isolatedHotspot != null || !expectedReason.equals(actualReason)) {
            throw new IllegalArgumentException("Unavailable hotspot assessment has an inconsistent reason.");
        }
    }
}
