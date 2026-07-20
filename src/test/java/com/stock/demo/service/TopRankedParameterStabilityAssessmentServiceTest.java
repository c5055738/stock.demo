package com.stock.demo.service;

import com.stock.demo.model.FrozenParameterPerformanceComparison;
import com.stock.demo.model.ParameterCandidateEvaluation;
import com.stock.demo.model.ParameterNeighborEvidence;
import com.stock.demo.model.ParameterNeighborhoodAnalysisResult;
import com.stock.demo.model.ParameterPerformanceComparisonResult;
import com.stock.demo.model.ParameterStabilityAssessmentResult;
import com.stock.demo.model.ParameterStabilityGrade;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class TopRankedParameterStabilityAssessmentServiceTest {

    private final TopRankedParameterStabilityAssessmentService service =
            new TopRankedParameterStabilityAssessmentService();

    @Test
    void rejectsNullStepSixteenComparisonInput() {
        assertThrows(IllegalArgumentException.class,
                () -> service.assess(null, unavailableNeighborhood("NEIGHBORHOOD_UNAVAILABLE")));
    }

    @Test
    void rejectsNullStepSeventeenNeighborhoodInput() {
        assertThrows(IllegalArgumentException.class,
                () -> service.assess(unavailableComparison("COMPARISON_UNAVAILABLE"), null));
    }

    @Test
    void propagatesStepSixteenUnavailableReasonUnchanged() {
        ParameterStabilityAssessmentResult result = service.assess(
                unavailableComparison("STEP_16_REASON"),
                stableNeighborhood(center())
        );

        assertFalse(result.available());
        assertEquals("STEP_16_REASON", result.unavailableReason());
    }

    @Test
    void propagatesStepSeventeenUnavailableReasonWhenComparisonIsAvailable() {
        ParameterStabilityAssessmentResult result = service.assess(
                comparisonResult(comparison(center(), 6, 16.0, 80.0)),
                unavailableNeighborhood("STEP_17_REASON")
        );

        assertFalse(result.available());
        assertEquals("STEP_17_REASON", result.unavailableReason());
    }

    @Test
    void stepSixteenUnavailableReasonTakesPrecedence() {
        ParameterStabilityAssessmentResult result = service.assess(
                unavailableComparison("STEP_16_REASON"),
                unavailableNeighborhood("STEP_17_REASON")
        );

        assertEquals("STEP_16_REASON", result.unavailableReason());
    }

    @Test
    void centerEvidenceMismatchReturnsDefinedUnavailableReason() {
        ParameterCandidateEvaluation comparisonCenter = center();
        ParameterCandidateEvaluation differentCenter = candidate(11, 30, 6, 20.0);

        ParameterStabilityAssessmentResult result = service.assess(
                comparisonResult(comparison(comparisonCenter, 6, 16.0, 80.0)),
                stableNeighborhood(differentCenter)
        );

        assertFalse(result.available());
        assertEquals(TopRankedParameterStabilityAssessmentService.CENTER_EVIDENCE_MISMATCH,
                result.unavailableReason());
    }

    @Test
    void centerConsistencyComparesAllCandidateValues() {
        ParameterCandidateEvaluation comparisonCenter = center();
        ParameterCandidateEvaluation samePeriodsDifferentMetric = candidate(
                10, 30, 6, 99.0, 2.0, 20.0, 12.0, -8.0
        );

        ParameterStabilityAssessmentResult result = service.assess(
                comparisonResult(comparison(comparisonCenter, 6, 16.0, 80.0)),
                stableNeighborhood(samePeriodsDifferentMetric)
        );

        assertFalse(result.available());
        assertEquals(TopRankedParameterStabilityAssessmentService.CENTER_EVIDENCE_MISMATCH,
                result.unavailableReason());
    }

    @Test
    void preservesExactOriginalRankOneComparisonObject() {
        ParameterCandidateEvaluation center = center();
        FrozenParameterPerformanceComparison comparison = comparison(center, 6, 16.0, 80.0);

        ParameterStabilityAssessmentResult result = service.assess(
                comparisonResult(comparison),
                stableNeighborhood(center)
        );

        assertSame(comparison, result.rankOneComparison());
    }

    @Test
    void preservesExactOriginalNeighborhoodAnalysisObject() {
        ParameterCandidateEvaluation center = center();
        ParameterNeighborhoodAnalysisResult neighborhood = stableNeighborhood(center);

        ParameterStabilityAssessmentResult result = service.assess(
                comparisonResult(comparison(center, 6, 16.0, 80.0)),
                neighborhood
        );

        assertSame(neighborhood, result.neighborhoodAnalysis());
    }

    @Test
    void nonPositiveInSampleReturnProducesInsufficient() {
        ParameterStabilityAssessmentResult result = assess(
                candidate(10, 30, 6, -0.25), 6, 2.0, null,
                neighborhood(candidate(10, 30, 6, -0.25), 4, 0, false)
        );

        assertGrade(result, ParameterStabilityGrade.INSUFFICIENT,
                ParameterStabilityAssessmentResult.NON_POSITIVE_IN_SAMPLE_GROSS_RETURN);
    }

    @Test
    void zeroInSampleReturnUsesDefinedInsufficientReason() {
        ParameterCandidateEvaluation center = candidate(10, 30, 6, 0.0);
        ParameterStabilityAssessmentResult result = assess(
                center, 6, 2.0, null, neighborhood(center, 4, 0, false)
        );

        assertEquals(ParameterStabilityAssessmentResult.NON_POSITIVE_IN_SAMPLE_GROSS_RETURN,
                result.assessmentReason());
    }

    @Test
    void negativeInSampleReturnUsesDefinedInsufficientReason() {
        ParameterCandidateEvaluation center = candidate(10, 30, 6, -10.0);
        ParameterStabilityAssessmentResult result = assess(
                center, 6, 2.0, null, neighborhood(center, 4, 0, false)
        );

        assertEquals(ParameterStabilityAssessmentResult.NON_POSITIVE_IN_SAMPLE_GROSS_RETURN,
                result.assessmentReason());
    }

    @Test
    void zeroOutOfSampleTradesProducesInsufficient() {
        ParameterStabilityAssessmentResult result = assess(center(), 0, 16.0, 80.0, stableNeighborhood(center()));

        assertGrade(result, ParameterStabilityGrade.INSUFFICIENT,
                ParameterStabilityAssessmentResult.INSUFFICIENT_OUT_OF_SAMPLE_TRADES);
    }

    @Test
    void fiveOutOfSampleTradesProducesInsufficient() {
        ParameterStabilityAssessmentResult result = assess(center(), 5, 16.0, 80.0, stableNeighborhood(center()));

        assertEquals(ParameterStabilityAssessmentResult.INSUFFICIENT_OUT_OF_SAMPLE_TRADES,
                result.assessmentReason());
    }

    @Test
    void exactlySixOutOfSampleTradesPassesTradeCountSufficiency() {
        ParameterStabilityAssessmentResult result = assess(center(), 6, 16.0, 80.0, stableNeighborhood(center()));

        assertEquals(ParameterStabilityGrade.MORE_STABLE, result.grade());
    }

    @Test
    void nullRetentionProducesInsufficient() {
        ParameterCandidateEvaluation center = center();
        FrozenParameterPerformanceComparison comparison = mockedComparison(center, 6, 16.0, null);

        ParameterStabilityAssessmentResult result = service.assess(
                mockedComparisonResult(comparison), stableNeighborhood(center)
        );

        assertGrade(result, ParameterStabilityGrade.INSUFFICIENT,
                ParameterStabilityAssessmentResult.PERFORMANCE_RETENTION_UNAVAILABLE);
    }

    @Test
    void fewerThanFourEligibleNeighborsProducesInsufficient() {
        ParameterCandidateEvaluation center = center();
        ParameterStabilityAssessmentResult result = assess(
                center, 6, 16.0, 80.0, neighborhood(center, 2, 1, false)
        );

        assertEquals(ParameterStabilityAssessmentResult.INSUFFICIENT_ELIGIBLE_NEIGHBORS,
                result.assessmentReason());
    }

    @Test
    void zeroEligibleNeighborsProducesInsufficient() {
        ParameterCandidateEvaluation center = center();
        ParameterStabilityAssessmentResult result = assess(
                center, 6, 16.0, 80.0, neighborhood(center, 0, 0, false)
        );

        assertEquals(ParameterStabilityAssessmentResult.INSUFFICIENT_ELIGIBLE_NEIGHBORS,
                result.assessmentReason());
    }

    @Test
    void threeEligibleNeighborsProducesInsufficient() {
        ParameterCandidateEvaluation center = center();
        ParameterStabilityAssessmentResult result = assess(
                center, 6, 16.0, 80.0, neighborhood(center, 3, 2, false)
        );

        assertEquals(ParameterStabilityAssessmentResult.INSUFFICIENT_ELIGIBLE_NEIGHBORS,
                result.assessmentReason());
    }

    @Test
    void exactlyFourEligibleNeighborsPassesNeighborhoodCountSufficiency() {
        ParameterCandidateEvaluation center = center();
        ParameterStabilityAssessmentResult result = assess(
                center, 6, 16.0, 80.0, neighborhood(center, 4, 3, false)
        );

        assertEquals(ParameterStabilityGrade.MORE_STABLE, result.grade());
    }

    @Test
    void nullSimilarNeighborPercentageProducesInsufficient() {
        ParameterCandidateEvaluation center = center();
        ParameterNeighborhoodAnalysisResult neighborhood = mockedNeighborhood(center, 4, null, false);

        ParameterStabilityAssessmentResult result = assess(center, 6, 16.0, 80.0, neighborhood);

        assertGrade(result, ParameterStabilityGrade.INSUFFICIENT,
                ParameterStabilityAssessmentResult.SIMILAR_NEIGHBOR_PERCENTAGE_UNAVAILABLE);
    }

    @Test
    void nullIsolatedHotspotAssessmentProducesInsufficient() {
        ParameterCandidateEvaluation center = center();
        ParameterNeighborhoodAnalysisResult neighborhood = mockedNeighborhood(center, 4, 75.0, null);

        ParameterStabilityAssessmentResult result = assess(center, 6, 16.0, 80.0, neighborhood);

        assertGrade(result, ParameterStabilityGrade.INSUFFICIENT,
                ParameterStabilityAssessmentResult.HOTSPOT_ASSESSMENT_UNAVAILABLE);
    }

    @Test
    void insufficientRulePrecedenceIsDeterministic() {
        ParameterCandidateEvaluation center = candidate(10, 30, 6, 0.0);
        FrozenParameterPerformanceComparison comparison = mockedComparison(center, 0, -1.0, null);
        ParameterNeighborhoodAnalysisResult neighborhood = mockedNeighborhood(center, 0, null, null);

        ParameterStabilityAssessmentResult result = service.assess(
                mockedComparisonResult(comparison), neighborhood
        );

        assertEquals(ParameterStabilityAssessmentResult.NON_POSITIVE_IN_SAMPLE_GROSS_RETURN,
                result.assessmentReason());
    }

    @Test
    void isolatedHotspotProducesFragile() {
        ParameterCandidateEvaluation center = center();
        ParameterStabilityAssessmentResult result = assess(
                center, 6, 16.0, 80.0, neighborhood(center, 4, 0, true)
        );

        assertGrade(result, ParameterStabilityGrade.FRAGILE,
                ParameterStabilityAssessmentResult.ISOLATED_HOTSPOT);
    }

    @Test
    void zeroOutOfSampleReturnProducesFragile() {
        ParameterCandidateEvaluation center = center();
        ParameterStabilityAssessmentResult result = assess(
                center, 6, 0.0, 30.0, neighborhood(center, 4, 1, false)
        );

        assertGrade(result, ParameterStabilityGrade.FRAGILE,
                ParameterStabilityAssessmentResult.NON_POSITIVE_OUT_OF_SAMPLE_GROSS_RETURN);
    }

    @Test
    void negativeOutOfSampleReturnProducesFragile() {
        ParameterCandidateEvaluation center = center();
        ParameterStabilityAssessmentResult result = assess(
                center, 6, -0.01, 30.0, neighborhood(center, 4, 1, false)
        );

        assertEquals(ParameterStabilityAssessmentResult.NON_POSITIVE_OUT_OF_SAMPLE_GROSS_RETURN,
                result.assessmentReason());
    }

    @Test
    void retentionBelowThirtyProducesFragile() {
        ParameterCandidateEvaluation center = center();
        ParameterStabilityAssessmentResult result = assess(
                center, 6, 6.0, Math.nextDown(30.0), neighborhood(center, 4, 3, false)
        );

        assertGrade(result, ParameterStabilityGrade.FRAGILE,
                ParameterStabilityAssessmentResult.LOW_PERFORMANCE_RETENTION);
    }

    @Test
    void retentionExactlyThirtyIsNotFragileThroughRetentionRule() {
        ParameterCandidateEvaluation center = center();
        ParameterStabilityAssessmentResult result = assess(
                center, 6, 6.0, 30.0, neighborhood(center, 4, 3, false)
        );

        assertEquals(ParameterStabilityGrade.MIXED, result.grade());
    }

    @Test
    void similarNeighborPercentageBelowTwentyFiveProducesFragile() {
        ParameterCandidateEvaluation center = center();
        ParameterStabilityAssessmentResult result = assess(
                center, 6, 16.0, 80.0, neighborhood(center, 5, 1, false)
        );

        assertGrade(result, ParameterStabilityGrade.FRAGILE,
                ParameterStabilityAssessmentResult.LOW_SIMILAR_NEIGHBOR_PERCENTAGE);
    }

    @Test
    void similarPercentageExactlyTwentyFiveIsNotFragileThroughSimilarityRule() {
        ParameterCandidateEvaluation center = center();
        ParameterStabilityAssessmentResult result = assess(
                center, 6, 16.0, 30.0, neighborhood(center, 4, 1, false)
        );

        assertEquals(ParameterStabilityGrade.MIXED, result.grade());
    }

    @Test
    void fragileReasonPrecedenceIsHotspotThenReturnThenRetentionThenSimilarity() {
        ParameterCandidateEvaluation center = center();
        assertEquals(ParameterStabilityAssessmentResult.ISOLATED_HOTSPOT,
                assess(center, 6, -1.0, 10.0, neighborhood(center, 4, 0, true)).assessmentReason());
        assertEquals(ParameterStabilityAssessmentResult.NON_POSITIVE_OUT_OF_SAMPLE_GROSS_RETURN,
                assess(center, 6, -1.0, 10.0, neighborhood(center, 5, 1, false)).assessmentReason());
        assertEquals(ParameterStabilityAssessmentResult.LOW_PERFORMANCE_RETENTION,
                assess(center, 6, 1.0, 10.0, neighborhood(center, 5, 1, false)).assessmentReason());
        assertEquals(ParameterStabilityAssessmentResult.LOW_SIMILAR_NEIGHBOR_PERCENTAGE,
                assess(center, 6, 1.0, 30.0, neighborhood(center, 5, 1, false)).assessmentReason());
    }

    @Test
    void moreStableRequiresPositiveOutOfSampleReturn() {
        ParameterCandidateEvaluation center = center();
        ParameterStabilityAssessmentResult result = assess(
                center, 6, 0.0, 80.0, stableNeighborhood(center)
        );

        assertEquals(ParameterStabilityGrade.FRAGILE, result.grade());
    }

    @Test
    void moreStableRequiresRetentionAtLeastSeventy() {
        ParameterCandidateEvaluation center = center();
        ParameterStabilityAssessmentResult result = assess(
                center, 6, 13.9, Math.nextDown(70.0), stableNeighborhood(center)
        );

        assertEquals(ParameterStabilityGrade.MIXED, result.grade());
    }

    @Test
    void moreStableRequiresSimilarityAtLeastSixty() {
        ParameterCandidateEvaluation center = center();
        ParameterStabilityAssessmentResult result = assess(
                center, 6, 16.0, 80.0, neighborhood(center, 7, 4, false)
        );

        assertEquals(ParameterStabilityGrade.MIXED, result.grade());
    }

    @Test
    void moreStableRequiresNoIsolatedHotspot() {
        ParameterCandidateEvaluation center = center();
        ParameterStabilityAssessmentResult result = assess(
                center, 6, 16.0, 80.0, neighborhood(center, 4, 0, true)
        );

        assertEquals(ParameterStabilityGrade.FRAGILE, result.grade());
    }

    @Test
    void exactRetentionSeventyAndSimilaritySixtyProduceMoreStable() {
        ParameterCandidateEvaluation center = center();
        ParameterStabilityAssessmentResult result = assess(
                center, 6, 14.0, 70.0, neighborhood(center, 5, 3, false)
        );

        assertGrade(result, ParameterStabilityGrade.MORE_STABLE,
                ParameterStabilityAssessmentResult.CONSISTENT_HISTORICAL_STABILITY_EVIDENCE);
    }

    @Test
    void retentionGreaterThanOneHundredIsAllowedForMoreStable() {
        ParameterCandidateEvaluation center = center();
        ParameterStabilityAssessmentResult result = assess(
                center, 6, 25.0, 125.0, stableNeighborhood(center)
        );

        assertEquals(ParameterStabilityGrade.MORE_STABLE, result.grade());
    }

    @Test
    void mixedIsReturnedForModerateRetention() {
        ParameterCandidateEvaluation center = center();
        ParameterStabilityAssessmentResult result = assess(
                center, 6, 10.0, 50.0, stableNeighborhood(center)
        );

        assertGrade(result, ParameterStabilityGrade.MIXED,
                ParameterStabilityAssessmentResult.MIXED_HISTORICAL_STABILITY_EVIDENCE);
    }

    @Test
    void mixedIsReturnedForModerateNeighborhoodSimilarity() {
        ParameterCandidateEvaluation center = center();
        ParameterStabilityAssessmentResult result = assess(
                center, 6, 16.0, 80.0, neighborhood(center, 5, 2, false)
        );

        assertEquals(ParameterStabilityGrade.MIXED, result.grade());
    }

    @Test
    void mixedIsReturnedWhenOneEvidenceDimensionIsStrongAndOtherModerate() {
        ParameterCandidateEvaluation center = center();
        ParameterStabilityAssessmentResult retentionModerate = assess(
                center, 6, 10.0, 50.0, stableNeighborhood(center)
        );
        ParameterStabilityAssessmentResult similarityModerate = assess(
                center, 6, 16.0, 80.0, neighborhood(center, 5, 2, false)
        );

        assertEquals(ParameterStabilityGrade.MIXED, retentionModerate.grade());
        assertEquals(ParameterStabilityGrade.MIXED, similarityModerate.grade());
    }

    @Test
    void performanceChangeDoesNotAffectGrade() {
        ParameterCandidateEvaluation center = center();
        ParameterNeighborhoodAnalysisResult neighborhood = stableNeighborhood(center);
        FrozenParameterPerformanceComparison first = comparison(center, 6, 16.0, 80.0, -4.0);
        FrozenParameterPerformanceComparison second = comparison(center, 6, 16.0, 80.0, 999.0);

        assertEquals(
                service.assess(comparisonResult(first), neighborhood).grade(),
                service.assess(comparisonResult(second), neighborhood).grade()
        );
    }

    @Test
    void winRateDoesNotAffectGrade() {
        assertIrrelevantCenterMetricDoesNotAffectGrade(
                candidate(10, 30, 6, 10.0, 2.0, 20.0, 12.0, -8.0),
                candidate(10, 30, 6, 90.0, 2.0, 20.0, 12.0, -8.0)
        );
    }

    @Test
    void averageReturnDoesNotAffectGrade() {
        assertIrrelevantCenterMetricDoesNotAffectGrade(
                candidate(10, 30, 6, 50.0, -99.0, 20.0, 12.0, -8.0),
                candidate(10, 30, 6, 50.0, 99.0, 20.0, 12.0, -8.0)
        );
    }

    @Test
    void volatilityDoesNotAffectGrade() {
        assertIrrelevantCenterMetricDoesNotAffectGrade(
                candidate(10, 30, 6, 50.0, 2.0, 20.0, 1.0, -8.0),
                candidate(10, 30, 6, 50.0, 2.0, 20.0, 99.0, -8.0)
        );
    }

    @Test
    void maximumDrawdownDoesNotAffectGrade() {
        assertIrrelevantCenterMetricDoesNotAffectGrade(
                candidate(10, 30, 6, 50.0, 2.0, 20.0, 12.0, -1.0),
                candidate(10, 30, 6, 50.0, 2.0, 20.0, 12.0, -99.0)
        );
    }

    @Test
    void repeatedCallsWithSameInputsProduceEqualResults() {
        ParameterCandidateEvaluation center = center();
        ParameterPerformanceComparisonResult comparison =
                comparisonResult(comparison(center, 6, 16.0, 80.0));
        ParameterNeighborhoodAnalysisResult neighborhood = stableNeighborhood(center);

        assertEquals(
                service.assess(comparison, neighborhood),
                service.assess(comparison, neighborhood)
        );
    }

    @Test
    void sourceComparisonListIsNotModified() {
        ParameterCandidateEvaluation center = center();
        FrozenParameterPerformanceComparison first = comparison(center, 6, 16.0, 80.0);
        FrozenParameterPerformanceComparison second = new FrozenParameterPerformanceComparison(
                2,
                candidate(11, 31, 6, 18.0),
                candidate(11, 31, 6, 12.0),
                -6.0,
                12.0 / 18.0 * 100.0,
                null
        );
        ParameterPerformanceComparisonResult source =
                new ParameterPerformanceComparisonResult(true, null, 2, List.of(first, second));
        List<FrozenParameterPerformanceComparison> before = List.copyOf(source.comparisons());

        service.assess(source, stableNeighborhood(center));

        assertEquals(before, source.comparisons());
    }

    @Test
    void sourceNeighborhoodListIsNotModified() {
        ParameterCandidateEvaluation center = center();
        ParameterNeighborhoodAnalysisResult neighborhood = stableNeighborhood(center);
        List<ParameterNeighborEvidence> before = List.copyOf(neighborhood.neighbors());

        service.assess(comparisonResult(comparison(center, 6, 16.0, 80.0)), neighborhood);

        assertEquals(before, neighborhood.neighbors());
    }

    @Test
    void availableResultRejectsNullGrade() {
        ParameterCandidateEvaluation center = center();
        assertThrows(IllegalArgumentException.class, () -> new ParameterStabilityAssessmentResult(
                true,
                null,
                null,
                ParameterStabilityAssessmentResult.MIXED_HISTORICAL_STABILITY_EVIDENCE,
                comparison(center, 6, 16.0, 80.0),
                stableNeighborhood(center)
        ));
    }

    @Test
    void availableResultRejectsBlankAssessmentReason() {
        ParameterCandidateEvaluation center = center();
        assertThrows(IllegalArgumentException.class, () -> new ParameterStabilityAssessmentResult(
                true, null, ParameterStabilityGrade.MIXED, " ",
                comparison(center, 6, 16.0, 80.0), stableNeighborhood(center)
        ));
    }

    @Test
    void availableResultRequiresRankOneComparison() {
        ParameterCandidateEvaluation center = center();
        FrozenParameterPerformanceComparison rankTwo = new FrozenParameterPerformanceComparison(
                2, center, candidate(10, 30, 6, 16.0), -4.0, 80.0, null
        );

        assertThrows(IllegalArgumentException.class, () -> new ParameterStabilityAssessmentResult(
                true, null, ParameterStabilityGrade.MIXED,
                ParameterStabilityAssessmentResult.MIXED_HISTORICAL_STABILITY_EVIDENCE,
                rankTwo, stableNeighborhood(center)
        ));
    }

    @Test
    void availableResultRequiresAvailableNeighborhoodAnalysis() {
        ParameterCandidateEvaluation center = center();
        assertThrows(IllegalArgumentException.class, () -> new ParameterStabilityAssessmentResult(
                true, null, ParameterStabilityGrade.MIXED,
                ParameterStabilityAssessmentResult.MIXED_HISTORICAL_STABILITY_EVIDENCE,
                comparison(center, 6, 16.0, 80.0), unavailableNeighborhood("UNAVAILABLE")
        ));
    }

    @Test
    void availableResultRejectsMismatchedCenterEvidence() {
        ParameterCandidateEvaluation center = center();
        assertThrows(IllegalArgumentException.class, () -> new ParameterStabilityAssessmentResult(
                true, null, ParameterStabilityGrade.MIXED,
                ParameterStabilityAssessmentResult.MIXED_HISTORICAL_STABILITY_EVIDENCE,
                comparison(center, 6, 16.0, 80.0),
                stableNeighborhood(candidate(11, 30, 6, 20.0))
        ));
    }

    @Test
    void moreStableRejectsIncompatibleAssessmentReason() {
        assertIncompatibleReasonRejected(
                ParameterStabilityGrade.MORE_STABLE,
                ParameterStabilityAssessmentResult.LOW_PERFORMANCE_RETENTION
        );
    }

    @Test
    void mixedRejectsIncompatibleAssessmentReason() {
        assertIncompatibleReasonRejected(
                ParameterStabilityGrade.MIXED,
                ParameterStabilityAssessmentResult.ISOLATED_HOTSPOT
        );
    }

    @Test
    void fragileRejectsIncompatibleAssessmentReason() {
        assertIncompatibleReasonRejected(
                ParameterStabilityGrade.FRAGILE,
                ParameterStabilityAssessmentResult.MIXED_HISTORICAL_STABILITY_EVIDENCE
        );
    }

    @Test
    void insufficientRejectsIncompatibleAssessmentReason() {
        assertIncompatibleReasonRejected(
                ParameterStabilityGrade.INSUFFICIENT,
                ParameterStabilityAssessmentResult.ISOLATED_HOTSPOT
        );
    }

    @Test
    void unavailableResultRejectsGradeEvidence() {
        ParameterCandidateEvaluation center = center();
        assertThrows(IllegalArgumentException.class, () -> new ParameterStabilityAssessmentResult(
                false,
                "UNAVAILABLE",
                ParameterStabilityGrade.MIXED,
                ParameterStabilityAssessmentResult.MIXED_HISTORICAL_STABILITY_EVIDENCE,
                comparison(center, 6, 16.0, 80.0),
                stableNeighborhood(center)
        ));
    }

    @Test
    void enumContainsExactlyFourRequiredValues() {
        assertArrayEquals(
                new ParameterStabilityGrade[]{
                        ParameterStabilityGrade.MORE_STABLE,
                        ParameterStabilityGrade.MIXED,
                        ParameterStabilityGrade.FRAGILE,
                        ParameterStabilityGrade.INSUFFICIENT
                },
                ParameterStabilityGrade.values()
        );
    }

    @Test
    void nonFiniteEvidenceGuardReturnsInsufficientWhenConstructible() {
        ParameterCandidateEvaluation center = center();
        ParameterCandidateEvaluation outOfSample = mock(ParameterCandidateEvaluation.class);
        when(outOfSample.numberOfTrades()).thenReturn(6);
        when(outOfSample.grossTotalReturn()).thenReturn(Double.NaN);
        FrozenParameterPerformanceComparison comparison = mock(FrozenParameterPerformanceComparison.class);
        when(comparison.rank()).thenReturn(1);
        when(comparison.inSampleCandidate()).thenReturn(center);
        when(comparison.outOfSampleCandidate()).thenReturn(outOfSample);
        when(comparison.performanceRetentionPercentage()).thenReturn(80.0);

        ParameterStabilityAssessmentResult result = service.assess(
                mockedComparisonResult(comparison), stableNeighborhood(center)
        );

        assertGrade(result, ParameterStabilityGrade.INSUFFICIENT,
                ParameterStabilityAssessmentResult.NON_FINITE_ASSESSMENT_EVIDENCE);
    }

    private ParameterStabilityAssessmentResult assess(
            ParameterCandidateEvaluation center,
            int outOfSampleTrades,
            double outOfSampleReturn,
            Double retention,
            ParameterNeighborhoodAnalysisResult neighborhood
    ) {
        FrozenParameterPerformanceComparison comparison = retention == null && center.grossTotalReturn() > 0
                ? mockedComparison(center, outOfSampleTrades, outOfSampleReturn, null)
                : comparison(center, outOfSampleTrades, outOfSampleReturn, retention);
        return service.assess(comparisonResult(comparison), neighborhood);
    }

    private static void assertGrade(ParameterStabilityAssessmentResult result,
                                    ParameterStabilityGrade expectedGrade,
                                    String expectedReason) {
        assertTrue(result.available());
        assertNull(result.unavailableReason());
        assertEquals(expectedGrade, result.grade());
        assertEquals(expectedReason, result.assessmentReason());
    }

    private void assertIrrelevantCenterMetricDoesNotAffectGrade(
            ParameterCandidateEvaluation firstCenter,
            ParameterCandidateEvaluation secondCenter
    ) {
        ParameterStabilityGrade firstGrade = assess(
                firstCenter, 6, 16.0, 80.0, stableNeighborhood(firstCenter)
        ).grade();
        ParameterStabilityGrade secondGrade = assess(
                secondCenter, 6, 16.0, 80.0, stableNeighborhood(secondCenter)
        ).grade();

        assertEquals(firstGrade, secondGrade);
    }

    private static void assertIncompatibleReasonRejected(ParameterStabilityGrade grade, String reason) {
        ParameterCandidateEvaluation center = center();
        assertThrows(IllegalArgumentException.class, () -> new ParameterStabilityAssessmentResult(
                true, null, grade, reason,
                comparison(center, 6, 16.0, 80.0), stableNeighborhood(center)
        ));
    }

    private static ParameterCandidateEvaluation center() {
        return candidate(10, 30, 6, 20.0);
    }

    private static ParameterCandidateEvaluation candidate(int shortPeriod,
                                                          int longPeriod,
                                                          int trades,
                                                          double grossReturn) {
        return candidate(shortPeriod, longPeriod, trades, 50.0, 2.0, grossReturn, 12.0, -8.0);
    }

    private static ParameterCandidateEvaluation candidate(int shortPeriod,
                                                          int longPeriod,
                                                          int trades,
                                                          double winRate,
                                                          double averageReturn,
                                                          double grossReturn,
                                                          double volatility,
                                                          double maxDrawdown) {
        return new ParameterCandidateEvaluation(
                shortPeriod,
                longPeriod,
                trades,
                winRate,
                averageReturn,
                grossReturn,
                volatility,
                maxDrawdown
        );
    }

    private static FrozenParameterPerformanceComparison comparison(
            ParameterCandidateEvaluation center,
            int outOfSampleTrades,
            double outOfSampleReturn,
            Double retention
    ) {
        return comparison(
                center,
                outOfSampleTrades,
                outOfSampleReturn,
                retention,
                outOfSampleReturn - center.grossTotalReturn()
        );
    }

    private static FrozenParameterPerformanceComparison comparison(
            ParameterCandidateEvaluation center,
            int outOfSampleTrades,
            double outOfSampleReturn,
            Double retention,
            double change
    ) {
        String unavailableReason = center.grossTotalReturn() > 0
                ? null
                : FrozenParameterPerformanceComparison.NON_POSITIVE_IN_SAMPLE_GROSS_RETURN;
        return new FrozenParameterPerformanceComparison(
                1,
                center,
                candidate(center.shortPeriod(), center.longPeriod(), outOfSampleTrades, outOfSampleReturn),
                change,
                retention,
                unavailableReason
        );
    }

    private static ParameterPerformanceComparisonResult comparisonResult(
            FrozenParameterPerformanceComparison... comparisons
    ) {
        return new ParameterPerformanceComparisonResult(
                true, null, comparisons.length, List.of(comparisons)
        );
    }

    private static ParameterPerformanceComparisonResult unavailableComparison(String reason) {
        return new ParameterPerformanceComparisonResult(false, reason, 0, List.of());
    }

    private static ParameterNeighborhoodAnalysisResult unavailableNeighborhood(String reason) {
        return new ParameterNeighborhoodAnalysisResult(
                false, reason, null, 0, 0, 0,
                null, null, null, null, null, List.of()
        );
    }

    private static ParameterNeighborhoodAnalysisResult stableNeighborhood(
            ParameterCandidateEvaluation center
    ) {
        return neighborhood(center, 5, 3, false);
    }

    private static ParameterNeighborhoodAnalysisResult neighborhood(
            ParameterCandidateEvaluation center,
            int eligibleCount,
            int similarCount,
            boolean isolated
    ) {
        List<int[]> pairs = neighborPairs(center.shortPeriod(), center.longPeriod());
        List<ParameterNeighborEvidence> evidence = new ArrayList<>();
        List<Double> eligibleReturns = new ArrayList<>();

        for (int index = 0; index < eligibleCount; index++) {
            int[] pair = pairs.get(index);
            boolean similar = center.grossTotalReturn() > 0 && index < similarCount;
            double grossReturn;
            if (similar) {
                grossReturn = center.grossTotalReturn() * 0.9;
            } else if (isolated) {
                grossReturn = center.grossTotalReturn() - 15.0 - index * 0.1;
            } else {
                grossReturn = center.grossTotalReturn() > 0
                        ? center.grossTotalReturn() * 0.795
                        : 1.0;
            }
            ParameterCandidateEvaluation neighbor = candidate(pair[0], pair[1], 6, grossReturn);
            evidence.add(new ParameterNeighborEvidence(
                    neighbor,
                    Math.abs(pair[0] - center.shortPeriod()),
                    Math.abs(pair[1] - center.longPeriod()),
                    true,
                    similar
            ));
            eligibleReturns.add(grossReturn);
        }

        Double median = median(eligibleReturns);
        Double gap = median == null ? null : center.grossTotalReturn() - median;
        Double similarPercentage = center.grossTotalReturn() > 0 && eligibleCount > 0
                ? (double) similarCount / eligibleCount * 100.0
                : null;
        Boolean hotspot = null;
        String hotspotReason;
        if (center.grossTotalReturn() <= 0) {
            hotspotReason = ParameterNeighborhoodAnalysisResult.NON_POSITIVE_CENTER_IN_SAMPLE_GROSS_RETURN;
        } else if (eligibleCount == 0) {
            hotspotReason = ParameterNeighborhoodAnalysisResult.NO_ELIGIBLE_NEIGHBORS;
        } else if (eligibleCount < 4) {
            hotspotReason = ParameterNeighborhoodAnalysisResult.INSUFFICIENT_ELIGIBLE_NEIGHBORS;
        } else {
            hotspot = isolated;
            hotspotReason = null;
        }

        return new ParameterNeighborhoodAnalysisResult(
                true,
                null,
                center,
                evidence.size(),
                eligibleCount,
                center.grossTotalReturn() > 0 ? similarCount : 0,
                similarPercentage,
                median,
                gap,
                hotspot,
                hotspotReason,
                evidence
        );
    }

    private static List<int[]> neighborPairs(int centerShort, int centerLong) {
        List<int[]> pairs = new ArrayList<>();
        for (int shortPeriod = centerShort - 2; shortPeriod <= centerShort + 2; shortPeriod++) {
            for (int longPeriod = centerLong - 2; longPeriod <= centerLong + 2; longPeriod++) {
                if ((shortPeriod != centerShort || longPeriod != centerLong)
                        && shortPeriod >= ParameterCandidateEvaluation.MIN_SHORT_PERIOD
                        && shortPeriod <= ParameterCandidateEvaluation.MAX_SHORT_PERIOD
                        && longPeriod >= ParameterCandidateEvaluation.MIN_LONG_PERIOD
                        && longPeriod <= ParameterCandidateEvaluation.MAX_LONG_PERIOD
                        && shortPeriod < longPeriod) {
                    pairs.add(new int[]{shortPeriod, longPeriod});
                }
            }
        }
        return pairs;
    }

    private static Double median(List<Double> values) {
        if (values.isEmpty()) {
            return null;
        }
        List<Double> sorted = values.stream().sorted().toList();
        int middle = sorted.size() / 2;
        return sorted.size() % 2 == 0
                ? (sorted.get(middle - 1) + sorted.get(middle)) / 2.0
                : sorted.get(middle);
    }

    private static FrozenParameterPerformanceComparison mockedComparison(
            ParameterCandidateEvaluation center,
            int outOfSampleTrades,
            double outOfSampleReturn,
            Double retention
    ) {
        ParameterCandidateEvaluation outOfSample =
                candidate(center.shortPeriod(), center.longPeriod(), outOfSampleTrades, outOfSampleReturn);
        FrozenParameterPerformanceComparison comparison = mock(FrozenParameterPerformanceComparison.class);
        when(comparison.rank()).thenReturn(1);
        when(comparison.inSampleCandidate()).thenReturn(center);
        when(comparison.outOfSampleCandidate()).thenReturn(outOfSample);
        when(comparison.performanceRetentionPercentage()).thenReturn(retention);
        return comparison;
    }

    private static ParameterPerformanceComparisonResult mockedComparisonResult(
            FrozenParameterPerformanceComparison comparison
    ) {
        ParameterPerformanceComparisonResult result = mock(ParameterPerformanceComparisonResult.class);
        when(result.available()).thenReturn(true);
        when(result.comparisons()).thenReturn(List.of(comparison));
        return result;
    }

    private static ParameterNeighborhoodAnalysisResult mockedNeighborhood(
            ParameterCandidateEvaluation center,
            int eligibleCount,
            Double similarPercentage,
            Boolean hotspot
    ) {
        ParameterNeighborhoodAnalysisResult result = mock(ParameterNeighborhoodAnalysisResult.class);
        when(result.available()).thenReturn(true);
        when(result.centerInSampleCandidate()).thenReturn(center);
        when(result.eligibleNeighborCount()).thenReturn(eligibleCount);
        when(result.similarNeighborPercentage()).thenReturn(similarPercentage);
        when(result.isolatedHotspot()).thenReturn(hotspot);
        return result;
    }
}
