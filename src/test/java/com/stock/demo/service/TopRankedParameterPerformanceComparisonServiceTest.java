package com.stock.demo.service;

import com.stock.demo.model.FrozenParameterOutOfSampleEvaluation;
import com.stock.demo.model.FrozenParameterPerformanceComparison;
import com.stock.demo.model.ParameterCandidateEvaluation;
import com.stock.demo.model.ParameterOutOfSampleEvaluationResult;
import com.stock.demo.model.ParameterPerformanceComparisonResult;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TopRankedParameterPerformanceComparisonServiceTest {

    private static final LocalDate START = LocalDate.of(2024, 1, 2);

    private final TopRankedParameterPerformanceComparisonService service =
            new TopRankedParameterPerformanceComparisonService();

    @Test
    void rejectsNullStepFifteenResult() {
        assertThrows(IllegalArgumentException.class, () -> service.compare(null));
    }

    @Test
    void propagatesUnavailableStepFifteenReason() {
        ParameterPerformanceComparisonResult result = service.compare(unavailable("SOURCE_UNAVAILABLE"));

        assertFalse(result.available());
        assertEquals("SOURCE_UNAVAILABLE", result.unavailableReason());
    }

    @Test
    void unavailableStepFifteenResultProducesZeroImmutableComparisons() {
        ParameterPerformanceComparisonResult result = service.compare(unavailable("NO_OUT_OF_SAMPLE_MARKET_DAYS"));

        assertEquals(0, result.comparedCandidates());
        assertTrue(result.comparisons().isEmpty());
        assertThrows(UnsupportedOperationException.class, () -> result.comparisons().add(null));
    }

    @Test
    void positiveInSampleReturnCalculatesChangeCorrectly() {
        FrozenParameterPerformanceComparison comparison = compare(evaluation(1, 5, 20, 6, 20.0, 4, 12.0));

        assertEquals(-8.0, comparison.grossTotalReturnChangePercentagePoints());
    }

    @Test
    void changeIsPercentagePointDifferenceRatherThanRelativePercentage() {
        FrozenParameterPerformanceComparison comparison = compare(evaluation(1, 5, 20, 6, 20.0, 4, 12.0));

        assertEquals(12.0 - 20.0, comparison.grossTotalReturnChangePercentagePoints());
        assertNotEquals((12.0 - 20.0) / 20.0 * 100,
                comparison.grossTotalReturnChangePercentagePoints());
    }

    @Test
    void positiveInSampleReturnCalculatesRetention() {
        FrozenParameterPerformanceComparison comparison = compare(evaluation(1, 5, 20, 6, 20.0, 4, 12.0));

        assertEquals(60.0, comparison.performanceRetentionPercentage());
        assertNull(comparison.retentionUnavailableReason());
    }

    @Test
    void retentionMayBeGreaterThanOneHundred() {
        FrozenParameterPerformanceComparison comparison = compare(evaluation(1, 5, 20, 6, 20.0, 4, 25.0));

        assertEquals(125.0, comparison.performanceRetentionPercentage());
    }

    @Test
    void retentionMayEqualZero() {
        FrozenParameterPerformanceComparison comparison = compare(evaluation(1, 5, 20, 6, 20.0, 0, 0.0));

        assertEquals(0.0, comparison.performanceRetentionPercentage());
    }

    @Test
    void retentionMayBeNegative() {
        FrozenParameterPerformanceComparison comparison = compare(evaluation(1, 5, 20, 6, 20.0, 2, -5.0));

        assertEquals(-25.0, comparison.performanceRetentionPercentage());
    }

    @Test
    void zeroInSampleReturnMakesRetentionUnavailable() {
        FrozenParameterPerformanceComparison comparison = compare(evaluation(1, 5, 20, 6, 0.0, 2, 4.0));

        assertNull(comparison.performanceRetentionPercentage());
        assertEquals(FrozenParameterPerformanceComparison.NON_POSITIVE_IN_SAMPLE_GROSS_RETURN,
                comparison.retentionUnavailableReason());
    }

    @Test
    void negativeInSampleReturnMakesRetentionUnavailable() {
        FrozenParameterPerformanceComparison comparison = compare(evaluation(1, 5, 20, 6, -10.0, 2, 4.0));

        assertNull(comparison.performanceRetentionPercentage());
        assertEquals(FrozenParameterPerformanceComparison.NON_POSITIVE_IN_SAMPLE_GROSS_RETURN,
                comparison.retentionUnavailableReason());
    }

    @Test
    void changeIsStillCalculatedWhenInSampleReturnIsZero() {
        FrozenParameterPerformanceComparison comparison = compare(evaluation(1, 5, 20, 6, 0.0, 2, -3.0));

        assertEquals(-3.0, comparison.grossTotalReturnChangePercentagePoints());
    }

    @Test
    void changeIsStillCalculatedWhenInSampleReturnIsNegative() {
        FrozenParameterPerformanceComparison comparison = compare(evaluation(1, 5, 20, 6, -10.0, 2, -4.0));

        assertEquals(6.0, comparison.grossTotalReturnChangePercentagePoints());
    }

    @Test
    void fullUnroundedPrecisionControlsChange() {
        FrozenParameterPerformanceComparison comparison = compare(evaluation(1, 5, 20, 6, 12.344, 6, 12.341));
        double expected = 12.341 - 12.344;

        assertEquals(expected, comparison.grossTotalReturnChangePercentagePoints());
        assertNotEquals(0.0, comparison.grossTotalReturnChangePercentagePoints());
    }

    @Test
    void fullUnroundedPrecisionIsPreservedForRetention() {
        FrozenParameterPerformanceComparison comparison = compare(evaluation(1, 5, 20, 6, 3.0, 6, 1.0));
        double expected = 1.0 / 3.0 * 100;

        assertEquals(expected, comparison.performanceRetentionPercentage());
        assertNotEquals(33.33, comparison.performanceRetentionPercentage());
    }

    @Test
    void allFiveEvaluationsProduceFiveComparisons() {
        ParameterOutOfSampleEvaluationResult input = available(
                evaluation(1, 5, 20, 6, 10, 3, 5),
                evaluation(2, 6, 21, 6, 11, 3, 6),
                evaluation(3, 7, 22, 6, 12, 3, 7),
                evaluation(4, 8, 23, 6, 13, 3, 8),
                evaluation(5, 9, 24, 6, 14, 3, 9)
        );

        ParameterPerformanceComparisonResult result = service.compare(input);

        assertTrue(result.available());
        assertEquals(5, result.comparedCandidates());
        assertEquals(5, result.comparisons().size());
    }

    @Test
    void existingRanksArePreserved() {
        ParameterPerformanceComparisonResult result = service.compare(available(
                evaluation(1, 12, 50, 6, 10, 3, 5),
                evaluation(2, 5, 20, 6, 10, 3, 5),
                evaluation(3, 10, 40, 6, 10, 3, 5)
        ));

        assertEquals(List.of(1, 2, 3), result.comparisons().stream()
                .map(FrozenParameterPerformanceComparison::rank)
                .toList());
    }

    @Test
    void existingOrderIsPreservedDespiteDifferentOutOfSamplePerformance() {
        FrozenParameterOutOfSampleEvaluation first = evaluation(1, 12, 50, 6, 10, 3, -100);
        FrozenParameterOutOfSampleEvaluation second = evaluation(2, 5, 20, 6, 10, 3, 100);

        ParameterPerformanceComparisonResult result = service.compare(available(first, second));

        assertEquals(List.of(first.inSampleCandidate(), second.inSampleCandidate()),
                result.comparisons().stream()
                        .map(FrozenParameterPerformanceComparison::inSampleCandidate)
                        .toList());
    }

    @Test
    void exactOriginalInSampleCandidateObjectIsPreserved() {
        ParameterCandidateEvaluation inSample = candidate(5, 20, 6, 10.0);
        ParameterCandidateEvaluation outOfSample = candidate(5, 20, 3, 5.0);

        FrozenParameterPerformanceComparison comparison = compare(
                new FrozenParameterOutOfSampleEvaluation(1, inSample, outOfSample)
        );

        assertSame(inSample, comparison.inSampleCandidate());
    }

    @Test
    void exactOriginalOutOfSampleCandidateObjectIsPreserved() {
        ParameterCandidateEvaluation inSample = candidate(5, 20, 6, 10.0);
        ParameterCandidateEvaluation outOfSample = candidate(5, 20, 3, 5.0);

        FrozenParameterPerformanceComparison comparison = compare(
                new FrozenParameterOutOfSampleEvaluation(1, inSample, outOfSample)
        );

        assertSame(outOfSample, comparison.outOfSampleCandidate());
    }

    @Test
    void zeroTradeOutOfSampleCandidateRemainsIncluded() {
        FrozenParameterPerformanceComparison comparison = compare(evaluation(1, 5, 20, 6, 10, 0, 0));

        assertEquals(0, comparison.outOfSampleCandidate().numberOfTrades());
    }

    @Test
    void fewerThanSixTradeOutOfSampleCandidateRemainsIncluded() {
        FrozenParameterPerformanceComparison comparison = compare(evaluation(1, 5, 20, 6, 10, 3, 2));

        assertEquals(3, comparison.outOfSampleCandidate().numberOfTrades());
    }

    @Test
    void negativeOutOfSampleReturnCandidateRemainsIncluded() {
        FrozenParameterPerformanceComparison comparison = compare(evaluation(1, 5, 20, 6, 10, 3, -5));

        assertEquals(-5.0, comparison.outOfSampleCandidate().grossTotalReturn());
    }

    @Test
    void sourceStepFifteenEvaluationsListIsNotReorderedOrModified() {
        List<FrozenParameterOutOfSampleEvaluation> source = new ArrayList<>(List.of(
                evaluation(1, 12, 50, 6, 10, 3, 2),
                evaluation(2, 5, 20, 6, 10, 3, 8)
        ));
        List<FrozenParameterOutOfSampleEvaluation> originalOrder = List.copyOf(source);
        ParameterOutOfSampleEvaluationResult input = available(source);

        service.compare(input);

        assertEquals(originalOrder, source);
        assertEquals(originalOrder, input.evaluations());
    }

    @Test
    void repeatedCallsWithSameInputProduceEqualResults() {
        ParameterOutOfSampleEvaluationResult input = available(
                evaluation(1, 5, 20, 6, 12.344, 3, 12.341),
                evaluation(2, 10, 50, 6, -2.0, 0, 0.0)
        );

        assertEquals(service.compare(input), service.compare(input));
    }

    @Test
    void comparisonsListIsImmutable() {
        ParameterPerformanceComparisonResult result = service.compare(available(
                evaluation(1, 5, 20, 6, 10, 3, 5)
        ));

        assertThrows(UnsupportedOperationException.class,
                () -> result.comparisons().add(result.comparisons().get(0)));
    }

    @Test
    void comparisonRejectsNullInSampleCandidate() {
        assertThrows(IllegalArgumentException.class, () -> new FrozenParameterPerformanceComparison(
                1, null, candidate(5, 20, 3, 5), 0, null,
                FrozenParameterPerformanceComparison.NON_POSITIVE_IN_SAMPLE_GROSS_RETURN
        ));
    }

    @Test
    void comparisonRejectsNullOutOfSampleCandidate() {
        assertThrows(IllegalArgumentException.class, () -> new FrozenParameterPerformanceComparison(
                1, candidate(5, 20, 6, 10), null, 0, 50.0, null
        ));
    }

    @Test
    void comparisonRejectsMismatchedShortPeriods() {
        assertThrows(IllegalArgumentException.class, () -> new FrozenParameterPerformanceComparison(
                1, candidate(5, 30, 6, 10), candidate(6, 30, 3, 5), -5, 50.0, null
        ));
    }

    @Test
    void comparisonRejectsMismatchedLongPeriods() {
        assertThrows(IllegalArgumentException.class, () -> new FrozenParameterPerformanceComparison(
                1, candidate(5, 20, 6, 10), candidate(5, 21, 3, 5), -5, 50.0, null
        ));
    }

    @Test
    void comparisonRejectsNonFiniteChange() {
        assertThrows(IllegalArgumentException.class, () -> new FrozenParameterPerformanceComparison(
                1, candidate(5, 20, 6, 10), candidate(5, 20, 3, 5),
                Double.NaN, 50.0, null
        ));
    }

    @Test
    void positiveInSampleReturnRequiresNonNullFiniteRetention() {
        assertThrows(IllegalArgumentException.class, () -> new FrozenParameterPerformanceComparison(
                1, candidate(5, 20, 6, 10), candidate(5, 20, 3, 5), -5, null, null
        ));
        assertThrows(IllegalArgumentException.class, () -> new FrozenParameterPerformanceComparison(
                1, candidate(5, 20, 6, 10), candidate(5, 20, 3, 5),
                -5, Double.POSITIVE_INFINITY, null
        ));
    }

    @Test
    void positiveInSampleReturnRejectsUnavailableReason() {
        assertThrows(IllegalArgumentException.class, () -> new FrozenParameterPerformanceComparison(
                1, candidate(5, 20, 6, 10), candidate(5, 20, 3, 5),
                -5, 50.0, FrozenParameterPerformanceComparison.NON_POSITIVE_IN_SAMPLE_GROSS_RETURN
        ));
    }

    @Test
    void nonPositiveInSampleReturnRequiresNullRetention() {
        assertThrows(IllegalArgumentException.class, () -> new FrozenParameterPerformanceComparison(
                1, candidate(5, 20, 6, 0), candidate(5, 20, 3, 5),
                5, 0.0, FrozenParameterPerformanceComparison.NON_POSITIVE_IN_SAMPLE_GROSS_RETURN
        ));
    }

    @Test
    void nonPositiveInSampleReturnRequiresExactUnavailableReason() {
        assertThrows(IllegalArgumentException.class, () -> new FrozenParameterPerformanceComparison(
                1, candidate(5, 20, 6, -1), candidate(5, 20, 3, 5),
                6, null, "OTHER_REASON"
        ));
    }

    @Test
    void resultRejectsInconsistentComparisonCounts() {
        FrozenParameterPerformanceComparison comparison = directComparison(1, 5, 20, 10, 5);

        assertThrows(IllegalArgumentException.class, () -> new ParameterPerformanceComparisonResult(
                true, null, 2, List.of(comparison)
        ));
    }

    @Test
    void availableComparisonRanksMustBeginAtOneAndRemainConsecutive() {
        assertThrows(IllegalArgumentException.class, () -> new ParameterPerformanceComparisonResult(
                true,
                null,
                2,
                List.of(directComparison(1, 5, 20, 10, 5), directComparison(3, 6, 21, 10, 5))
        ));

        ParameterPerformanceComparisonResult valid = new ParameterPerformanceComparisonResult(
                true,
                null,
                2,
                List.of(directComparison(1, 5, 20, 10, 5), directComparison(2, 6, 21, 10, 5))
        );
        assertEquals(List.of(1, 2), valid.comparisons().stream()
                .map(FrozenParameterPerformanceComparison::rank)
                .toList());
    }

    @Test
    void unavailableResultRejectsComparisonEvidence() {
        assertThrows(IllegalArgumentException.class, () -> new ParameterPerformanceComparisonResult(
                false,
                "UNAVAILABLE",
                1,
                List.of(directComparison(1, 5, 20, 10, 5))
        ));
    }

    @Test
    void serviceRejectsCalculatedNonFiniteChange() {
        ParameterOutOfSampleEvaluationResult input = available(evaluation(
                1, 5, 20, 6, -Double.MAX_VALUE, 3, Double.MAX_VALUE
        ));

        assertThrows(IllegalArgumentException.class, () -> service.compare(input));
    }

    @Test
    void serviceRejectsCalculatedNonFiniteRetention() {
        ParameterOutOfSampleEvaluationResult input = available(evaluation(
                1, 5, 20, 6, Double.MIN_VALUE, 3, Double.MAX_VALUE
        ));

        assertThrows(IllegalArgumentException.class, () -> service.compare(input));
    }

    private FrozenParameterPerformanceComparison compare(FrozenParameterOutOfSampleEvaluation evaluation) {
        return service.compare(available(evaluation)).comparisons().get(0);
    }

    private ParameterOutOfSampleEvaluationResult available(FrozenParameterOutOfSampleEvaluation... evaluations) {
        return available(List.of(evaluations));
    }

    private ParameterOutOfSampleEvaluationResult available(List<FrozenParameterOutOfSampleEvaluation> evaluations) {
        return new ParameterOutOfSampleEvaluationResult(
                true,
                null,
                evaluations.size(),
                200,
                30,
                START,
                START.plusDays(29),
                evaluations
        );
    }

    private ParameterOutOfSampleEvaluationResult unavailable(String reason) {
        return new ParameterOutOfSampleEvaluationResult(
                false, reason, 0, 0, 0, null, null, List.of()
        );
    }

    private FrozenParameterOutOfSampleEvaluation evaluation(int rank,
                                                            int shortPeriod,
                                                            int longPeriod,
                                                            int inSampleTrades,
                                                            double inSampleReturn,
                                                            int outOfSampleTrades,
                                                            double outOfSampleReturn) {
        return new FrozenParameterOutOfSampleEvaluation(
                rank,
                candidate(shortPeriod, longPeriod, inSampleTrades, inSampleReturn),
                candidate(shortPeriod, longPeriod, outOfSampleTrades, outOfSampleReturn)
        );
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

    private FrozenParameterPerformanceComparison directComparison(int rank,
                                                                  int shortPeriod,
                                                                  int longPeriod,
                                                                  double inSampleReturn,
                                                                  double outOfSampleReturn) {
        ParameterCandidateEvaluation inSample = candidate(shortPeriod, longPeriod, 6, inSampleReturn);
        ParameterCandidateEvaluation outOfSample = candidate(shortPeriod, longPeriod, 3, outOfSampleReturn);
        double change = outOfSampleReturn - inSampleReturn;
        Double retention = inSampleReturn > 0 ? outOfSampleReturn / inSampleReturn * 100 : null;
        String reason = inSampleReturn > 0
                ? null
                : FrozenParameterPerformanceComparison.NON_POSITIVE_IN_SAMPLE_GROSS_RETURN;
        return new FrozenParameterPerformanceComparison(
                rank, inSample, outOfSample, change, retention, reason
        );
    }
}
