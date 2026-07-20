package com.stock.demo.service;

import com.stock.demo.model.FrozenParameterPerformanceComparison;
import com.stock.demo.model.ParameterCandidateEvaluation;
import com.stock.demo.model.ParameterGridSearchResult;
import com.stock.demo.model.ParameterNeighborEvidence;
import com.stock.demo.model.ParameterNeighborhoodAnalysisResult;
import com.stock.demo.model.ParameterPerformanceComparisonResult;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TopRankedParameterNeighborhoodAnalysisServiceTest {

    private static final LocalDate START = LocalDate.of(2020, 1, 2);

    private final TopRankedParameterNeighborhoodAnalysisService service =
            new TopRankedParameterNeighborhoodAnalysisService();

    @Test
    void rejectsNullGridSearchResult() {
        assertThrows(IllegalArgumentException.class,
                () -> service.analyze(null, comparison(candidate(10, 30, 6, 20))));
    }

    @Test
    void rejectsNullComparisonResult() {
        assertThrows(IllegalArgumentException.class,
                () -> service.analyze(grid(candidate(10, 30, 6, 20)), null));
    }

    @Test
    void propagatesUnavailableStepSixteenReason() {
        ParameterNeighborhoodAnalysisResult result = service.analyze(
                grid(candidate(10, 30, 6, 20)),
                unavailableComparison("STEP_16_UNAVAILABLE")
        );

        assertFalse(result.available());
        assertEquals("STEP_16_UNAVAILABLE", result.unavailableReason());
    }

    @Test
    void propagatesUnavailableGridSearchReason() {
        ParameterNeighborhoodAnalysisResult result = service.analyze(
                unavailableGrid("GRID_UNAVAILABLE"),
                comparison(candidate(10, 30, 6, 20))
        );

        assertFalse(result.available());
        assertEquals("GRID_UNAVAILABLE", result.unavailableReason());
    }

    @Test
    void stepSixteenUnavailableReasonTakesPrecedence() {
        ParameterNeighborhoodAnalysisResult result = service.analyze(
                unavailableGrid("GRID_UNAVAILABLE"),
                unavailableComparison("COMPARISON_UNAVAILABLE")
        );

        assertEquals("COMPARISON_UNAVAILABLE", result.unavailableReason());
    }

    @Test
    void rankOneStepSixteenCandidateIsUsedAsCenter() {
        ParameterCandidateEvaluation rankOne = candidate(12, 50, 6, 20);
        ParameterCandidateEvaluation rankTwo = candidate(5, 20, 6, 100);
        ParameterPerformanceComparisonResult comparison = comparisons(rankOne, rankTwo);

        ParameterNeighborhoodAnalysisResult result = service.analyze(grid(
                candidate(12, 50, 6, 20),
                candidate(5, 20, 6, 100)
        ), comparison);

        assertEquals(12, result.centerInSampleCandidate().shortPeriod());
        assertEquals(50, result.centerInSampleCandidate().longPeriod());
    }

    @Test
    void exactOriginalCenterCandidateObjectIsPreserved() {
        ParameterCandidateEvaluation center = candidate(10, 30, 6, 20);

        ParameterNeighborhoodAnalysisResult result = service.analyze(
                grid(candidate(10, 30, 6, 20)),
                comparison(center)
        );

        assertSame(center, result.centerInSampleCandidate());
    }

    @Test
    void centerLookupUsesPeriodsRatherThanObjectIdentity() {
        ParameterCandidateEvaluation center = candidate(10, 30, 6, 20);
        ParameterCandidateEvaluation distinctGridCandidate = candidate(10, 30, 8, 99);

        ParameterNeighborhoodAnalysisResult result = service.analyze(
                grid(distinctGridCandidate),
                comparison(center)
        );

        assertTrue(result.available());
        assertSame(center, result.centerInSampleCandidate());
    }

    @Test
    void missingCenterReturnsDefinedUnavailableReason() {
        ParameterNeighborhoodAnalysisResult result = service.analyze(
                grid(candidate(11, 30, 6, 10)),
                comparison(candidate(10, 30, 6, 20))
        );

        assertFalse(result.available());
        assertEquals(TopRankedParameterNeighborhoodAnalysisService.CENTER_PARAMETER_NOT_FOUND_IN_GRID_SEARCH,
                result.unavailableReason());
    }

    @Test
    void includesCandidateAtShortAndLongDistanceTwo() {
        ParameterCandidateEvaluation neighbor = candidate(12, 32, 6, 10);

        ParameterNeighborhoodAnalysisResult result = analyze(candidate(10, 30, 6, 20), neighbor);

        assertEquals(1, result.neighborCandidateCount());
        assertEquals(2, result.neighbors().get(0).shortPeriodDistance());
        assertEquals(2, result.neighbors().get(0).longPeriodDistance());
    }

    @Test
    void excludesCandidateAtShortDistanceThree() {
        ParameterNeighborhoodAnalysisResult result = analyze(
                candidate(10, 30, 6, 20),
                candidate(13, 30, 6, 20)
        );

        assertTrue(result.neighbors().isEmpty());
    }

    @Test
    void excludesCandidateAtLongDistanceThree() {
        ParameterNeighborhoodAnalysisResult result = analyze(
                candidate(10, 30, 6, 20),
                candidate(10, 33, 6, 20)
        );

        assertTrue(result.neighbors().isEmpty());
    }

    @Test
    void excludesCenterPairItself() {
        ParameterNeighborhoodAnalysisResult result = analyze(candidate(10, 30, 6, 20));

        assertEquals(0, result.neighborCandidateCount());
        assertTrue(result.neighbors().isEmpty());
    }

    @Test
    void handlesBoundaryParametersUsingOnlyActualGridCandidates() {
        ParameterCandidateEvaluation center = candidate(5, 20, 6, 20);
        ParameterCandidateEvaluation first = candidate(5, 22, 6, 10);
        ParameterCandidateEvaluation second = candidate(7, 20, 6, 10);

        ParameterNeighborhoodAnalysisResult result = analyze(center, first, second);

        assertEquals(List.of(first, second), result.neighbors().stream()
                .map(ParameterNeighborEvidence::candidate)
                .toList());
    }

    @Test
    void neighborEvidencePreservesGridSourceOrder() {
        ParameterCandidateEvaluation first = candidate(11, 31, 6, 3);
        ParameterCandidateEvaluation second = candidate(9, 29, 6, 30);
        ParameterCandidateEvaluation third = candidate(12, 28, 6, 5);

        ParameterNeighborhoodAnalysisResult result = analyze(
                candidate(10, 30, 6, 20),
                first,
                second,
                third
        );

        assertEquals(List.of(first, second, third), result.neighbors().stream()
                .map(ParameterNeighborEvidence::candidate)
                .toList());
    }

    @Test
    void exactlySixCompletedTradesIsEligible() {
        ParameterNeighborhoodAnalysisResult result = analyze(
                candidate(10, 30, 6, 20),
                candidate(11, 30, 6, 10)
        );

        assertTrue(result.neighbors().get(0).eligible());
    }

    @Test
    void fiveCompletedTradesIsIneligible() {
        ParameterNeighborhoodAnalysisResult result = analyze(
                candidate(10, 30, 6, 20),
                candidate(11, 30, 5, 20)
        );

        assertFalse(result.neighbors().get(0).eligible());
    }

    @Test
    void ineligibleCandidateIsNeverSimilar() {
        ParameterNeighborhoodAnalysisResult result = analyze(
                candidate(10, 30, 6, 20),
                candidate(11, 30, 5, 100)
        );

        assertFalse(result.neighbors().get(0).similar());
    }

    @Test
    void similarityRequiresPositiveCenterReturn() {
        ParameterNeighborhoodAnalysisResult result = analyze(
                candidate(10, 30, 6, 0),
                candidate(11, 30, 6, 100)
        );

        assertFalse(result.neighbors().get(0).similar());
    }

    @Test
    void similarityRequiresPositiveNeighborReturn() {
        ParameterNeighborhoodAnalysisResult result = analyze(
                candidate(10, 30, 6, 20),
                candidate(11, 30, 6, 0)
        );

        assertFalse(result.neighbors().get(0).similar());
    }

    @Test
    void neighborExactlyAtEightyPercentIsSimilar() {
        ParameterNeighborhoodAnalysisResult result = analyze(
                candidate(10, 30, 6, 20),
                candidate(11, 30, 6, 16)
        );

        assertTrue(result.neighbors().get(0).similar());
    }

    @Test
    void neighborBelowEightyPercentIsNotSimilar() {
        ParameterNeighborhoodAnalysisResult result = analyze(
                candidate(10, 30, 6, 20),
                candidate(11, 30, 6, Math.nextDown(16.0))
        );

        assertFalse(result.neighbors().get(0).similar());
    }

    @Test
    void eightyPercentComparisonUsesFullUnroundedPrecision() {
        double centerReturn = 12.344;
        double threshold = centerReturn * 0.80;
        ParameterNeighborhoodAnalysisResult result = analyze(
                candidate(10, 30, 6, centerReturn),
                candidate(11, 30, 6, threshold),
                candidate(9, 30, 6, Math.nextDown(threshold))
        );

        assertTrue(result.neighbors().get(0).similar());
        assertFalse(result.neighbors().get(1).similar());
    }

    @Test
    void neighborEligibleAndSimilarCountsAreCorrect() {
        ParameterNeighborhoodAnalysisResult result = analyze(
                candidate(10, 30, 6, 20),
                candidate(11, 30, 6, 16),
                candidate(9, 30, 6, 17),
                candidate(10, 31, 6, 5),
                candidate(10, 29, 5, 100)
        );

        assertEquals(4, result.neighborCandidateCount());
        assertEquals(3, result.eligibleNeighborCount());
        assertEquals(2, result.similarNeighborCount());
    }

    @Test
    void similarPercentageUsesDoubleDivision() {
        ParameterNeighborhoodAnalysisResult result = analyze(
                candidate(10, 30, 6, 20),
                candidate(11, 30, 6, 16),
                candidate(9, 30, 6, 5),
                candidate(10, 31, 6, 6),
                candidate(10, 29, 6, 7)
        );

        assertEquals(25.0, result.similarNeighborPercentage());
    }

    @Test
    void similarPercentagePreservesRepeatingPrecision() {
        ParameterNeighborhoodAnalysisResult result = analyze(
                candidate(10, 30, 6, 20),
                candidate(11, 30, 6, 16),
                candidate(9, 30, 6, 17),
                candidate(10, 31, 6, 5)
        );
        double expected = 2.0 / 3.0 * 100.0;

        assertEquals(expected, result.similarNeighborPercentage());
    }

    @Test
    void similarPercentageIsNullWhenCenterReturnIsZero() {
        ParameterNeighborhoodAnalysisResult result = analyze(
                candidate(10, 30, 6, 0),
                candidate(11, 30, 6, 10)
        );

        assertNull(result.similarNeighborPercentage());
    }

    @Test
    void similarPercentageIsNullWhenCenterReturnIsNegative() {
        ParameterNeighborhoodAnalysisResult result = analyze(
                candidate(10, 30, 6, -1),
                candidate(11, 30, 6, 10)
        );

        assertNull(result.similarNeighborPercentage());
    }

    @Test
    void similarPercentageIsNullWhenThereAreNoEligibleNeighbors() {
        ParameterNeighborhoodAnalysisResult result = analyze(
                candidate(10, 30, 6, 20),
                candidate(11, 30, 5, 20)
        );

        assertNull(result.similarNeighborPercentage());
    }

    @Test
    void oddEligibleNeighborCountProducesMedian() {
        ParameterNeighborhoodAnalysisResult result = analyze(
                candidate(10, 30, 6, 20),
                candidate(11, 30, 6, 9),
                candidate(9, 30, 6, 3),
                candidate(10, 31, 6, 6)
        );

        assertEquals(6.0, result.medianEligibleNeighborGrossTotalReturn());
    }

    @Test
    void evenEligibleNeighborCountProducesArithmeticMeanMedian() {
        ParameterNeighborhoodAnalysisResult result = analyze(
                candidate(10, 30, 6, 20),
                candidate(11, 30, 6, 2),
                candidate(9, 30, 6, 8),
                candidate(10, 31, 6, 4),
                candidate(10, 29, 6, 6)
        );

        assertEquals(5.0, result.medianEligibleNeighborGrossTotalReturn());
    }

    @Test
    void medianExcludesIneligibleNeighbors() {
        ParameterNeighborhoodAnalysisResult result = analyze(
                candidate(10, 30, 6, 20),
                candidate(11, 30, 6, 4),
                candidate(9, 30, 6, 8),
                candidate(10, 31, 5, 100)
        );

        assertEquals(6.0, result.medianEligibleNeighborGrossTotalReturn());
    }

    @Test
    void medianCalculationDoesNotReorderNeighborEvidence() {
        ParameterCandidateEvaluation first = candidate(11, 30, 6, 9);
        ParameterCandidateEvaluation second = candidate(9, 30, 6, 1);
        ParameterCandidateEvaluation third = candidate(10, 31, 6, 5);

        ParameterNeighborhoodAnalysisResult result = analyze(
                candidate(10, 30, 6, 20), first, second, third
        );

        assertEquals(List.of(first, second, third), result.neighbors().stream()
                .map(ParameterNeighborEvidence::candidate)
                .toList());
        assertEquals(5.0, result.medianEligibleNeighborGrossTotalReturn());
    }

    @Test
    void centerMinusMedianGapUsesPercentagePointSubtraction() {
        ParameterNeighborhoodAnalysisResult result = analyze(
                candidate(10, 30, 6, 20),
                candidate(11, 30, 6, 5),
                candidate(9, 30, 6, 7)
        );

        assertEquals(20.0 - 6.0, result.centerMinusMedianNeighborReturnPercentagePoints());
    }

    @Test
    void gapRemainsAvailableWithFewerThanFourEligibleNeighbors() {
        ParameterNeighborhoodAnalysisResult result = analyze(
                candidate(10, 30, 6, 20),
                candidate(11, 30, 6, 5)
        );

        assertEquals(15.0, result.centerMinusMedianNeighborReturnPercentagePoints());
        assertNull(result.isolatedHotspot());
    }

    @Test
    void noEligibleNeighborsProducesNullMedianAndGap() {
        ParameterNeighborhoodAnalysisResult result = analyze(
                candidate(10, 30, 6, 20),
                candidate(11, 30, 5, 5)
        );

        assertNull(result.medianEligibleNeighborGrossTotalReturn());
        assertNull(result.centerMinusMedianNeighborReturnPercentagePoints());
    }

    @Test
    void nonPositiveCenterMakesHotspotUnavailableWithExactReason() {
        ParameterNeighborhoodAnalysisResult result = analyze(
                candidate(10, 30, 6, 0),
                candidate(11, 30, 6, 5),
                candidate(9, 30, 6, 6),
                candidate(10, 31, 6, 7),
                candidate(10, 29, 6, 8)
        );

        assertNull(result.isolatedHotspot());
        assertEquals(ParameterNeighborhoodAnalysisResult.NON_POSITIVE_CENTER_IN_SAMPLE_GROSS_RETURN,
                result.hotspotUnavailableReason());
    }

    @Test
    void positiveCenterWithZeroEligibleNeighborsUsesExactReason() {
        ParameterNeighborhoodAnalysisResult result = analyze(
                candidate(10, 30, 6, 20),
                candidate(11, 30, 5, 5)
        );

        assertNull(result.isolatedHotspot());
        assertEquals(ParameterNeighborhoodAnalysisResult.NO_ELIGIBLE_NEIGHBORS,
                result.hotspotUnavailableReason());
    }

    @Test
    void oneToThreeEligibleNeighborsUsesInsufficientReason() {
        ParameterNeighborhoodAnalysisResult result = analyze(
                candidate(10, 30, 6, 20),
                candidate(11, 30, 6, 5),
                candidate(9, 30, 6, 6),
                candidate(10, 31, 6, 7)
        );

        assertNull(result.isolatedHotspot());
        assertEquals(ParameterNeighborhoodAnalysisResult.INSUFFICIENT_ELIGIBLE_NEIGHBORS,
                result.hotspotUnavailableReason());
    }

    @Test
    void fourEligibleNeighborsMakesHotspotAssessmentAvailable() {
        ParameterNeighborhoodAnalysisResult result = hotspotResult(5, 6, 7, 8);

        assertTrue(result.isolatedHotspot());
        assertNull(result.hotspotUnavailableReason());
    }

    @Test
    void belowTwentyFivePercentSimilarAndGapAboveTenProducesHotspot() {
        ParameterNeighborhoodAnalysisResult result = hotspotResult(5, 6, 7, 8);

        assertEquals(0.0, result.similarNeighborPercentage());
        assertTrue(result.centerMinusMedianNeighborReturnPercentagePoints() > 10.0);
        assertTrue(result.isolatedHotspot());
    }

    @Test
    void exactlyTwentyFivePercentSimilarIsNotHotspot() {
        ParameterNeighborhoodAnalysisResult result = hotspotResult(16, 5, 6, 7);

        assertEquals(25.0, result.similarNeighborPercentage());
        assertFalse(result.isolatedHotspot());
    }

    @Test
    void gapExactlyTenSatisfiesHotspotGapCondition() {
        ParameterNeighborhoodAnalysisResult result = hotspotResult(8, 10, 10, 12);

        assertEquals(10.0, result.centerMinusMedianNeighborReturnPercentagePoints());
        assertEquals(0.0, result.similarNeighborPercentage());
        assertTrue(result.isolatedHotspot());
    }

    @Test
    void gapBelowTenProducesNoHotspot() {
        ParameterNeighborhoodAnalysisResult result = hotspotResult(11, 11, 12, 12);

        assertTrue(result.centerMinusMedianNeighborReturnPercentagePoints() < 10.0);
        assertFalse(result.isolatedHotspot());
    }

    @Test
    void similarPercentageAtLeastTwentyFiveProducesNoHotspot() {
        ParameterNeighborhoodAnalysisResult result = hotspotResult(16, 17, 1, 2);

        assertEquals(50.0, result.similarNeighborPercentage());
        assertTrue(result.centerMinusMedianNeighborReturnPercentagePoints() >= 10.0);
        assertFalse(result.isolatedHotspot());
    }

    @Test
    void bothHotspotConditionsAreRequired() {
        ParameterNeighborhoodAnalysisResult insufficientGap = hotspotResult(11, 11, 12, 12);
        ParameterNeighborhoodAnalysisResult insufficientSimilarity = hotspotResult(16, 5, 6, 7);

        assertFalse(insufficientGap.isolatedHotspot());
        assertFalse(insufficientSimilarity.isolatedHotspot());
    }

    @Test
    void sourceGridCandidateListIsNotModified() {
        ParameterCandidateEvaluation center = candidate(10, 30, 6, 20);
        List<ParameterCandidateEvaluation> source = new ArrayList<>(List.of(
                candidate(11, 30, 6, 9), center, candidate(9, 30, 6, 1)
        ));
        List<ParameterCandidateEvaluation> originalOrder = List.copyOf(source);
        ParameterGridSearchResult grid = grid(source);

        service.analyze(grid, comparison(center));

        assertEquals(originalOrder, source);
        assertEquals(originalOrder, grid.candidates());
    }

    @Test
    void sourceComparisonListIsNotModified() {
        ParameterCandidateEvaluation center = candidate(10, 30, 6, 20);
        ParameterCandidateEvaluation second = candidate(5, 20, 6, 10);
        ParameterPerformanceComparisonResult comparison = comparisons(center, second);
        List<FrozenParameterPerformanceComparison> originalOrder = List.copyOf(comparison.comparisons());

        service.analyze(grid(center, candidate(11, 30, 6, 5)), comparison);

        assertEquals(originalOrder, comparison.comparisons());
    }

    @Test
    void preservesExactOriginalNeighborCandidateObjects() {
        ParameterCandidateEvaluation neighbor = candidate(11, 30, 6, 5);

        ParameterNeighborhoodAnalysisResult result = analyze(candidate(10, 30, 6, 20), neighbor);

        assertSame(neighbor, result.neighbors().get(0).candidate());
    }

    @Test
    void repeatedCallsWithSameInputsProduceEqualResults() {
        ParameterCandidateEvaluation center = candidate(10, 30, 6, 20);
        ParameterGridSearchResult grid = grid(
                center,
                candidate(11, 30, 6, 5),
                candidate(9, 30, 6, 6)
        );
        ParameterPerformanceComparisonResult comparison = comparison(center);

        assertEquals(service.analyze(grid, comparison), service.analyze(grid, comparison));
    }

    @Test
    void returnedNeighborsListIsImmutable() {
        ParameterNeighborhoodAnalysisResult result = analyze(
                candidate(10, 30, 6, 20),
                candidate(11, 30, 6, 5)
        );

        assertThrows(UnsupportedOperationException.class,
                () -> result.neighbors().add(result.neighbors().get(0)));
    }

    @Test
    void neighborEvidenceRejectsNullCandidate() {
        assertThrows(IllegalArgumentException.class,
                () -> new ParameterNeighborEvidence(null, 1, 0, true, false));
    }

    @Test
    void neighborEvidenceRejectsDistancesOutsideZeroToTwo() {
        ParameterCandidateEvaluation candidate = candidate(11, 30, 6, 5);

        assertThrows(IllegalArgumentException.class,
                () -> new ParameterNeighborEvidence(candidate, -1, 0, true, false));
        assertThrows(IllegalArgumentException.class,
                () -> new ParameterNeighborEvidence(candidate, 0, 3, true, false));
    }

    @Test
    void neighborEvidenceRejectsBothDistancesZero() {
        assertThrows(IllegalArgumentException.class, () -> new ParameterNeighborEvidence(
                candidate(10, 30, 6, 5), 0, 0, true, false
        ));
    }

    @Test
    void neighborEvidenceRejectsEligibilityInconsistentWithTradeCount() {
        assertThrows(IllegalArgumentException.class, () -> new ParameterNeighborEvidence(
                candidate(11, 30, 5, 5), 1, 0, true, false
        ));
    }

    @Test
    void neighborEvidenceRejectsSimilarTrueForIneligibleCandidate() {
        assertThrows(IllegalArgumentException.class, () -> new ParameterNeighborEvidence(
                candidate(11, 30, 5, 5), 1, 0, false, true
        ));
    }

    @Test
    void analysisResultRejectsInconsistentCounts() {
        ParameterCandidateEvaluation center = candidate(10, 30, 6, 20);
        ParameterNeighborEvidence evidence = evidence(center, candidate(11, 30, 6, 5), false);

        assertThrows(IllegalArgumentException.class, () -> new ParameterNeighborhoodAnalysisResult(
                true, null, center, 2, 1, 0, 0.0, 5.0, 15.0,
                null, ParameterNeighborhoodAnalysisResult.INSUFFICIENT_ELIGIBLE_NEIGHBORS,
                List.of(evidence)
        ));
    }

    @Test
    void availableResultRejectsNeighborOutsideCenterBoundary() {
        ParameterCandidateEvaluation center = candidate(10, 30, 6, 20);
        ParameterNeighborEvidence misleadingEvidence = new ParameterNeighborEvidence(
                candidate(13, 30, 6, 5), 2, 0, true, false
        );

        assertThrows(IllegalArgumentException.class, () -> new ParameterNeighborhoodAnalysisResult(
                true, null, center, 1, 1, 0, 0.0, 5.0, 15.0,
                null, ParameterNeighborhoodAnalysisResult.INSUFFICIENT_ELIGIBLE_NEIGHBORS,
                List.of(misleadingEvidence)
        ));
    }

    @Test
    void availableResultRejectsDuplicateParameterPairs() {
        ParameterCandidateEvaluation center = candidate(10, 30, 6, 20);
        ParameterCandidateEvaluation neighbor = candidate(11, 30, 6, 5);
        ParameterNeighborEvidence first = evidence(center, neighbor, false);
        ParameterNeighborEvidence duplicate = evidence(center, neighbor, false);

        assertThrows(IllegalArgumentException.class, () -> new ParameterNeighborhoodAnalysisResult(
                true, null, center, 2, 2, 0, 0.0, 5.0, 15.0,
                null, ParameterNeighborhoodAnalysisResult.INSUFFICIENT_ELIGIBLE_NEIGHBORS,
                List.of(first, duplicate)
        ));
    }

    @Test
    void availableResultEnforcesHotspotAvailabilityInvariants() {
        ParameterCandidateEvaluation center = candidate(10, 30, 6, 20);
        List<ParameterNeighborEvidence> evidence = List.of(
                evidence(center, candidate(11, 30, 6, 5), false),
                evidence(center, candidate(9, 30, 6, 6), false),
                evidence(center, candidate(10, 31, 6, 7), false),
                evidence(center, candidate(10, 29, 6, 8), false)
        );

        assertThrows(IllegalArgumentException.class, () -> new ParameterNeighborhoodAnalysisResult(
                true, null, center, 4, 4, 0, 0.0, 6.5, 13.5,
                null, null, evidence
        ));
    }

    @Test
    void unavailableResultRejectsNeighborhoodEvidence() {
        ParameterCandidateEvaluation center = candidate(10, 30, 6, 20);

        assertThrows(IllegalArgumentException.class, () -> new ParameterNeighborhoodAnalysisResult(
                false, "UNAVAILABLE", center, 0, 0, 0,
                null, null, null, null, null, List.of()
        ));
    }

    @Test
    void existingCandidateModelPreventsNonFiniteCenterEvidence() {
        assertThrows(IllegalArgumentException.class,
                () -> candidate(10, 30, 6, Double.NaN));
    }

    @Test
    void existingCandidateModelPreventsNonFiniteNeighborEvidence() {
        assertThrows(IllegalArgumentException.class,
                () -> candidate(11, 30, 6, Double.POSITIVE_INFINITY));
    }

    private ParameterNeighborhoodAnalysisResult analyze(ParameterCandidateEvaluation center,
                                                        ParameterCandidateEvaluation... neighbors) {
        List<ParameterCandidateEvaluation> candidates = new ArrayList<>();
        candidates.add(center);
        candidates.addAll(List.of(neighbors));
        return service.analyze(grid(candidates), comparison(center));
    }

    private ParameterNeighborhoodAnalysisResult hotspotResult(double first,
                                                              double second,
                                                              double third,
                                                              double fourth) {
        return analyze(
                candidate(10, 30, 6, 20),
                candidate(11, 30, 6, first),
                candidate(9, 30, 6, second),
                candidate(10, 31, 6, third),
                candidate(10, 29, 6, fourth)
        );
    }

    private ParameterGridSearchResult grid(ParameterCandidateEvaluation... candidates) {
        return grid(List.of(candidates));
    }

    private ParameterGridSearchResult grid(List<ParameterCandidateEvaluation> candidates) {
        return new ParameterGridSearchResult(
                true,
                null,
                candidates.size(),
                300,
                210,
                90,
                200,
                10,
                START,
                START.plusDays(200),
                START.plusDays(209),
                START.plusDays(210),
                START.plusDays(299),
                candidates
        );
    }

    private ParameterGridSearchResult unavailableGrid(String reason) {
        return new ParameterGridSearchResult(
                false, reason, 0, 0, 0, 0, 0, 0,
                null, null, null, null, null, List.of()
        );
    }

    private ParameterPerformanceComparisonResult comparison(ParameterCandidateEvaluation center) {
        return comparisons(center);
    }

    private ParameterPerformanceComparisonResult comparisons(ParameterCandidateEvaluation... candidates) {
        List<FrozenParameterPerformanceComparison> comparisons = new ArrayList<>();
        for (int index = 0; index < candidates.length; index++) {
            ParameterCandidateEvaluation inSample = candidates[index];
            ParameterCandidateEvaluation outOfSample = candidate(
                    inSample.shortPeriod(),
                    inSample.longPeriod(),
                    0,
                    0
            );
            Double retention = inSample.grossTotalReturn() > 0 ? 0.0 : null;
            String reason = inSample.grossTotalReturn() > 0
                    ? null
                    : FrozenParameterPerformanceComparison.NON_POSITIVE_IN_SAMPLE_GROSS_RETURN;
            comparisons.add(new FrozenParameterPerformanceComparison(
                    index + 1,
                    inSample,
                    outOfSample,
                    -inSample.grossTotalReturn(),
                    retention,
                    reason
            ));
        }
        return new ParameterPerformanceComparisonResult(true, null, comparisons.size(), comparisons);
    }

    private ParameterPerformanceComparisonResult unavailableComparison(String reason) {
        return new ParameterPerformanceComparisonResult(false, reason, 0, List.of());
    }

    private ParameterCandidateEvaluation candidate(int shortPeriod,
                                                   int longPeriod,
                                                   int numberOfTrades,
                                                   double grossTotalReturn) {
        return new ParameterCandidateEvaluation(
                shortPeriod,
                longPeriod,
                numberOfTrades,
                50.0,
                1.0,
                grossTotalReturn,
                10.0,
                -5.0
        );
    }

    private ParameterNeighborEvidence evidence(ParameterCandidateEvaluation center,
                                               ParameterCandidateEvaluation neighbor,
                                               boolean similar) {
        return new ParameterNeighborEvidence(
                neighbor,
                Math.abs(neighbor.shortPeriod() - center.shortPeriod()),
                Math.abs(neighbor.longPeriod() - center.longPeriod()),
                neighbor.numberOfTrades() >= 6,
                similar
        );
    }
}
