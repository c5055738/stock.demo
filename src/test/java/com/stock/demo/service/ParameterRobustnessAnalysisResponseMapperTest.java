package com.stock.demo.service;

import com.stock.demo.model.FrozenParameterPerformanceComparison;
import com.stock.demo.model.ParameterCandidateEvaluation;
import com.stock.demo.model.ParameterCandidateRankingResult;
import com.stock.demo.model.ParameterGridSearchResult;
import com.stock.demo.model.ParameterNeighborhoodAnalysisResult;
import com.stock.demo.model.ParameterOutOfSampleEvaluationResult;
import com.stock.demo.model.ParameterPerformanceComparisonResult;
import com.stock.demo.model.ParameterRobustnessAnalysisPipelineResult;
import com.stock.demo.model.ParameterRobustnessAnalysisResponse;
import com.stock.demo.model.ParameterStabilityAssessmentResult;
import com.stock.demo.model.ParameterStabilityGrade;
import org.junit.jupiter.api.Test;

import java.lang.reflect.RecordComponent;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ParameterRobustnessAnalysisResponseMapperTest {

    private static final LocalDate IS_START = LocalDate.of(2021, 1, 4);
    private static final LocalDate IS_END = LocalDate.of(2024, 6, 28);
    private static final LocalDate OOS_START = LocalDate.of(2024, 7, 1);
    private static final LocalDate OOS_END = LocalDate.of(2026, 1, 2);

    private final ParameterRobustnessAnalysisResponseMapper mapper =
            new ParameterRobustnessAnalysisResponseMapper();

    @Test
    void rejectsNullPipelineInput() {
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> mapper.map(null)
        );
        assertEquals(
                "Parameter robustness analysis pipeline result must not be null.",
                exception.getMessage()
        );
    }

    @Test
    void mapsAvailableStatusGradeReasonCountAndPeriodBoundaries() {
        Fixture fixture = fixture(ParameterStabilityGrade.MORE_STABLE, List.of(comparison(1)), true);

        ParameterRobustnessAnalysisResponse response = mapper.map(fixture.pipelineResult);

        assertTrue(response.available());
        assertNull(response.unavailableReason());
        assertEquals(ParameterStabilityGrade.MORE_STABLE, response.stabilityGrade());
        assertEquals("CONSISTENT_HISTORICAL_STABILITY_EVIDENCE", response.assessmentReason());
        assertEquals(7_830, response.testedCombinations());
        assertEquals(IS_START, response.inSampleStartDate());
        assertEquals(IS_END, response.inSampleEndDate());
        assertEquals(OOS_START, response.outOfSampleStartDate());
        assertEquals(OOS_END, response.outOfSampleEndDate());
    }

    @Test
    void mapsEverySupportedStabilityGradeIncludingAvailableInsufficient() {
        for (ParameterStabilityGrade grade : ParameterStabilityGrade.values()) {
            Fixture fixture = fixture(grade, List.of(comparison(1)), true);
            ParameterRobustnessAnalysisResponse response = mapper.map(fixture.pipelineResult);
            assertTrue(response.available());
            assertEquals(grade, response.stabilityGrade());
        }
    }

    @Test
    void mapsUnavailableStatusAndPreservesExactReason() {
        ParameterRobustnessAnalysisPipelineResult pipeline = mockPipeline(false);
        when(pipeline.unavailableReason()).thenReturn("EXACT_UNAVAILABLE_REASON");

        ParameterRobustnessAnalysisResponse response = mapper.map(pipeline);

        assertFalse(response.available());
        assertEquals("EXACT_UNAVAILABLE_REASON", response.unavailableReason());
        assertNull(response.stabilityGrade());
        assertNull(response.assessmentReason());
        assertTrue(response.topCandidates().isEmpty());
        assertNull(response.neighborhood());
    }

    @Test
    void preservesCandidateOrderAndMapsAllCandidateFieldsWithoutRounding() {
        FrozenParameterPerformanceComparison first = comparison(1, 5, 20, 17.123456789, 9.876543219);
        FrozenParameterPerformanceComparison second = comparison(2, 6, 21, 16.333333333, 8.222222222);
        Fixture fixture = fixture(ParameterStabilityGrade.MIXED, List.of(first, second), true);

        List<ParameterRobustnessAnalysisResponse.TopCandidateResponse> candidates =
                mapper.map(fixture.pipelineResult).topCandidates();

        assertEquals(List.of(1, 2), candidates.stream().map(
                ParameterRobustnessAnalysisResponse.TopCandidateResponse::rank).toList());
        ParameterRobustnessAnalysisResponse.TopCandidateResponse candidate = candidates.get(0);
        assertEquals(5, candidate.shortPeriod());
        assertEquals(20, candidate.longPeriod());
        assertEquals(6, candidate.inSampleCompletedTrades());
        assertEquals(17.123456789, candidate.inSampleGrossTotalReturn());
        assertEquals(5, candidate.outOfSampleCompletedTrades());
        assertEquals(9.876543219, candidate.outOfSampleGrossTotalReturn());
        assertEquals(
                first.grossTotalReturnChangePercentagePoints(),
                candidate.grossTotalReturnChangePercentagePoints()
        );
        assertEquals(57.6790123, candidate.performanceRetentionPercentage());
        assertNull(candidate.retentionUnavailableReason());
    }

    @Test
    void mapsNoMoreThanFiveCandidateSummaries() {
        List<FrozenParameterPerformanceComparison> comparisons = java.util.stream.IntStream.rangeClosed(1, 6)
                .mapToObj(this::comparison)
                .toList();
        Fixture fixture = fixture(ParameterStabilityGrade.MIXED, comparisons, true);

        List<ParameterRobustnessAnalysisResponse.TopCandidateResponse> candidates =
                mapper.map(fixture.pipelineResult).topCandidates();

        assertEquals(5, candidates.size());
        assertEquals(List.of(1, 2, 3, 4, 5), candidates.stream().map(
                ParameterRobustnessAnalysisResponse.TopCandidateResponse::rank).toList());
    }

    @Test
    void preservesNullRetentionAndItsUnavailableReason() {
        FrozenParameterPerformanceComparison comparison = comparisonWithUnavailableRetention(1);
        Fixture fixture = fixture(ParameterStabilityGrade.INSUFFICIENT, List.of(comparison), true);

        ParameterRobustnessAnalysisResponse.TopCandidateResponse candidate =
                mapper.map(fixture.pipelineResult).topCandidates().get(0);

        assertNull(candidate.performanceRetentionPercentage());
        assertEquals(
                FrozenParameterPerformanceComparison.NON_POSITIVE_IN_SAMPLE_GROSS_RETURN,
                candidate.retentionUnavailableReason()
        );
    }

    @Test
    void mapsAvailableNeighborhoodValuesWithoutRounding() {
        Fixture fixture = fixture(ParameterStabilityGrade.FRAGILE, List.of(comparison(1)), true);

        ParameterRobustnessAnalysisResponse.NeighborhoodResponse neighborhood =
                mapper.map(fixture.pipelineResult).neighborhood();

        assertEquals(11, neighborhood.eligibleNeighborCount());
        assertEquals(63.636363636, neighborhood.similarNeighborPercentage());
        assertEquals(Boolean.TRUE, neighborhood.isolatedHotspot());
        assertEquals(12.345678901, neighborhood.medianEligibleNeighborGrossTotalReturn());
        assertEquals(4.777777777, neighborhood.centerMinusMedianNeighborReturnPercentagePoints());
    }

    @Test
    void preservesFalseAndNullNeighborhoodEvidenceValues() {
        Fixture fixture = fixture(ParameterStabilityGrade.MIXED, List.of(comparison(1)), true);
        when(fixture.neighborhoodResult.similarNeighborPercentage()).thenReturn(null);
        when(fixture.neighborhoodResult.isolatedHotspot()).thenReturn(false);
        when(fixture.neighborhoodResult.medianEligibleNeighborGrossTotalReturn()).thenReturn(null);
        when(fixture.neighborhoodResult.centerMinusMedianNeighborReturnPercentagePoints()).thenReturn(null);

        ParameterRobustnessAnalysisResponse.NeighborhoodResponse neighborhood =
                mapper.map(fixture.pipelineResult).neighborhood();

        assertNull(neighborhood.similarNeighborPercentage());
        assertEquals(Boolean.FALSE, neighborhood.isolatedHotspot());
        assertNull(neighborhood.medianEligibleNeighborGrossTotalReturn());
        assertNull(neighborhood.centerMinusMedianNeighborReturnPercentagePoints());

        when(fixture.neighborhoodResult.isolatedHotspot()).thenReturn(null);
        assertNull(mapper.map(fixture.pipelineResult).neighborhood().isolatedHotspot());
    }

    @Test
    void unavailableNeighborhoodMapsToNull() {
        Fixture fixture = fixture(ParameterStabilityGrade.INSUFFICIENT, List.of(comparison(1)), false);
        assertNull(mapper.map(fixture.pipelineResult).neighborhood());
    }

    @Test
    void mapperNeverAccessesFullGridCandidateList() {
        Fixture fixture = fixture(ParameterStabilityGrade.MORE_STABLE, List.of(comparison(1)), true);

        mapper.map(fixture.pipelineResult);

        verify(fixture.gridSearchResult, never()).candidates();
    }

    @Test
    void mapperDoesNotModifyComparisonListAndRepeatedMappingIsDeterministic() {
        List<FrozenParameterPerformanceComparison> comparisons = new ArrayList<>(
                List.of(comparison(1), comparison(2))
        );
        List<FrozenParameterPerformanceComparison> original = List.copyOf(comparisons);
        Fixture fixture = fixture(ParameterStabilityGrade.MORE_STABLE, comparisons, true);

        ParameterRobustnessAnalysisResponse first = mapper.map(fixture.pipelineResult);
        ParameterRobustnessAnalysisResponse second = mapper.map(fixture.pipelineResult);

        assertEquals(original, comparisons);
        assertEquals(first, second);
    }

    @Test
    void responseTopCandidatesListIsImmutable() {
        Fixture fixture = fixture(ParameterStabilityGrade.MORE_STABLE, List.of(comparison(1)), true);
        List<ParameterRobustnessAnalysisResponse.TopCandidateResponse> candidates =
                mapper.map(fixture.pipelineResult).topCandidates();

        assertThrows(UnsupportedOperationException.class, candidates::clear);
    }

    @Test
    void responseRecordComponentsAreExactlyTheCompactContract() {
        assertArrayEquals(new String[]{
                        "available", "unavailableReason", "stabilityGrade", "assessmentReason",
                        "testedCombinations", "inSampleStartDate", "inSampleEndDate",
                        "outOfSampleStartDate", "outOfSampleEndDate", "topCandidates", "neighborhood"
                }, componentNames(ParameterRobustnessAnalysisResponse.class));
        assertArrayEquals(new String[]{
                        "rank", "shortPeriod", "longPeriod", "inSampleCompletedTrades",
                        "inSampleGrossTotalReturn", "outOfSampleCompletedTrades",
                        "outOfSampleGrossTotalReturn", "grossTotalReturnChangePercentagePoints",
                        "performanceRetentionPercentage", "retentionUnavailableReason"
                }, componentNames(ParameterRobustnessAnalysisResponse.TopCandidateResponse.class));
        assertArrayEquals(new String[]{
                        "eligibleNeighborCount", "similarNeighborPercentage", "isolatedHotspot",
                        "medianEligibleNeighborGrossTotalReturn",
                        "centerMinusMedianNeighborReturnPercentagePoints"
                }, componentNames(ParameterRobustnessAnalysisResponse.NeighborhoodResponse.class));
    }

    @Test
    void responseComponentsDoNotExposeRawPipelineStageTypes() {
        List<Class<?>> forbiddenTypes = List.of(
                ParameterRobustnessAnalysisPipelineResult.class,
                ParameterGridSearchResult.class,
                ParameterCandidateRankingResult.class,
                ParameterOutOfSampleEvaluationResult.class,
                ParameterPerformanceComparisonResult.class,
                ParameterNeighborhoodAnalysisResult.class,
                ParameterStabilityAssessmentResult.class,
                ParameterCandidateEvaluation.class
        );

        for (RecordComponent component : ParameterRobustnessAnalysisResponse.class.getRecordComponents()) {
            assertFalse(forbiddenTypes.contains(component.getType()));
        }
    }

    @Test
    void responseRejectsNullCandidateListNullEntryAndMoreThanFiveEntries() {
        assertThrows(NullPointerException.class, () -> response(true, null));
        assertThrows(NullPointerException.class, () -> response(true, java.util.Arrays.asList(
                candidateResponse(1), null)));
        assertThrows(IllegalArgumentException.class, () -> response(
                true,
                java.util.stream.IntStream.rangeClosed(1, 6).mapToObj(this::candidateResponse).toList()
        ));
    }

    @Test
    void responseDefensivelyCopiesCandidateList() {
        List<ParameterRobustnessAnalysisResponse.TopCandidateResponse> source =
                new ArrayList<>(List.of(candidateResponse(1)));
        ParameterRobustnessAnalysisResponse response = response(true, source);

        source.clear();

        assertEquals(1, response.topCandidates().size());
    }

    @Test
    void availableResponseValidationEnforcesStabilityEvidence() {
        assertThrows(IllegalArgumentException.class, () -> new ParameterRobustnessAnalysisResponse(
                true, "NOT_ALLOWED", ParameterStabilityGrade.MIXED, "reason", 0,
                null, null, null, null, List.of(), null));
        assertThrows(IllegalArgumentException.class, () -> new ParameterRobustnessAnalysisResponse(
                true, null, null, "reason", 0,
                null, null, null, null, List.of(), null));
        assertThrows(IllegalArgumentException.class, () -> new ParameterRobustnessAnalysisResponse(
                true, null, ParameterStabilityGrade.MIXED, null, 0,
                null, null, null, null, List.of(), null));
        assertThrows(IllegalArgumentException.class, () -> new ParameterRobustnessAnalysisResponse(
                true, null, ParameterStabilityGrade.MIXED, "  ", 0,
                null, null, null, null, List.of(), null));
    }

    @Test
    void unavailableResponseValidationEnforcesReasonAndRejectsStabilityEvidence() {
        assertThrows(IllegalArgumentException.class, () -> unavailableResponse(null, null, null));
        assertThrows(IllegalArgumentException.class, () -> unavailableResponse(" ", null, null));
        assertThrows(IllegalArgumentException.class, () -> unavailableResponse(
                "reason", ParameterStabilityGrade.FRAGILE, null));
        assertThrows(IllegalArgumentException.class, () -> unavailableResponse(
                "reason", null, "assessment"));

        ParameterRobustnessAnalysisResponse response = unavailableResponse("reason", null, null);
        assertTrue(response.topCandidates().isEmpty());
    }

    @Test
    void availableResponseAcceptsInsufficientGrade() {
        ParameterRobustnessAnalysisResponse response = new ParameterRobustnessAnalysisResponse(
                true, null, ParameterStabilityGrade.INSUFFICIENT,
                "INSUFFICIENT_OUT_OF_SAMPLE_TRADES", 7_830,
                IS_START, IS_END, OOS_START, OOS_END, List.of(), null
        );
        assertEquals(ParameterStabilityGrade.INSUFFICIENT, response.stabilityGrade());
    }

    private Fixture fixture(ParameterStabilityGrade grade,
                            List<FrozenParameterPerformanceComparison> comparisons,
                            boolean neighborhoodAvailable) {
        ParameterRobustnessAnalysisPipelineResult pipeline = mock(ParameterRobustnessAnalysisPipelineResult.class);
        ParameterGridSearchResult grid = mock(ParameterGridSearchResult.class);
        ParameterPerformanceComparisonResult performance = mock(ParameterPerformanceComparisonResult.class);
        ParameterNeighborhoodAnalysisResult neighborhood = mock(ParameterNeighborhoodAnalysisResult.class);
        ParameterStabilityAssessmentResult stability = mock(ParameterStabilityAssessmentResult.class);

        when(pipeline.available()).thenReturn(true);
        when(pipeline.gridSearchResult()).thenReturn(grid);
        when(pipeline.performanceComparisonResult()).thenReturn(performance);
        when(pipeline.neighborhoodAnalysisResult()).thenReturn(neighborhood);
        when(pipeline.stabilityAssessmentResult()).thenReturn(stability);
        when(grid.testedCombinations()).thenReturn(7_830);
        when(grid.inSampleStartDate()).thenReturn(IS_START);
        when(grid.inSampleEndDate()).thenReturn(IS_END);
        when(grid.outOfSampleStartDate()).thenReturn(OOS_START);
        when(grid.outOfSampleEndDate()).thenReturn(OOS_END);
        when(performance.comparisons()).thenReturn(comparisons);
        when(neighborhood.available()).thenReturn(neighborhoodAvailable);
        when(neighborhood.eligibleNeighborCount()).thenReturn(11);
        when(neighborhood.similarNeighborPercentage()).thenReturn(63.636363636);
        when(neighborhood.isolatedHotspot()).thenReturn(true);
        when(neighborhood.medianEligibleNeighborGrossTotalReturn()).thenReturn(12.345678901);
        when(neighborhood.centerMinusMedianNeighborReturnPercentagePoints()).thenReturn(4.777777777);
        when(stability.grade()).thenReturn(grade);
        when(stability.assessmentReason()).thenReturn(reasonFor(grade));
        return new Fixture(pipeline, grid, neighborhood);
    }

    private ParameterRobustnessAnalysisPipelineResult mockPipeline(boolean available) {
        ParameterRobustnessAnalysisPipelineResult pipeline = mock(ParameterRobustnessAnalysisPipelineResult.class);
        ParameterGridSearchResult grid = mock(ParameterGridSearchResult.class);
        ParameterPerformanceComparisonResult performance = mock(ParameterPerformanceComparisonResult.class);
        ParameterNeighborhoodAnalysisResult neighborhood = mock(ParameterNeighborhoodAnalysisResult.class);
        ParameterStabilityAssessmentResult stability = mock(ParameterStabilityAssessmentResult.class);
        when(pipeline.available()).thenReturn(available);
        when(pipeline.gridSearchResult()).thenReturn(grid);
        when(pipeline.performanceComparisonResult()).thenReturn(performance);
        when(pipeline.neighborhoodAnalysisResult()).thenReturn(neighborhood);
        when(pipeline.stabilityAssessmentResult()).thenReturn(stability);
        when(performance.comparisons()).thenReturn(List.of());
        when(neighborhood.available()).thenReturn(false);
        return pipeline;
    }

    private FrozenParameterPerformanceComparison comparison(int rank) {
        return comparison(rank, 5 + rank - 1, 20 + rank - 1, 17.123456789, 9.876543219);
    }

    private FrozenParameterPerformanceComparison comparison(int rank,
                                                             int shortPeriod,
                                                             int longPeriod,
                                                             double inSampleReturn,
                                                             double outOfSampleReturn) {
        ParameterCandidateEvaluation inSample = new ParameterCandidateEvaluation(
                shortPeriod, longPeriod, 6, 50.123, 2.345, inSampleReturn, 14.567, -8.901);
        ParameterCandidateEvaluation outOfSample = new ParameterCandidateEvaluation(
                shortPeriod, longPeriod, 5, 40.123, 1.234, outOfSampleReturn, 16.789, -9.012);
        return new FrozenParameterPerformanceComparison(
                rank,
                inSample,
                outOfSample,
                outOfSampleReturn - inSampleReturn,
                57.6790123,
                null
        );
    }

    private FrozenParameterPerformanceComparison comparisonWithUnavailableRetention(int rank) {
        ParameterCandidateEvaluation inSample = new ParameterCandidateEvaluation(
                5, 20, 6, 40, -1, -2.123, 14, -8);
        ParameterCandidateEvaluation outOfSample = new ParameterCandidateEvaluation(
                5, 20, 5, 40, -2, -3.456, 16, -9);
        return new FrozenParameterPerformanceComparison(
                rank,
                inSample,
                outOfSample,
                -1.333,
                null,
                FrozenParameterPerformanceComparison.NON_POSITIVE_IN_SAMPLE_GROSS_RETURN
        );
    }

    private String reasonFor(ParameterStabilityGrade grade) {
        return switch (grade) {
            case MORE_STABLE -> "CONSISTENT_HISTORICAL_STABILITY_EVIDENCE";
            case MIXED -> "MIXED_HISTORICAL_STABILITY_EVIDENCE";
            case FRAGILE -> "ISOLATED_HOTSPOT";
            case INSUFFICIENT -> "INSUFFICIENT_OUT_OF_SAMPLE_TRADES";
        };
    }

    private String[] componentNames(Class<?> recordType) {
        return java.util.Arrays.stream(recordType.getRecordComponents())
                .map(RecordComponent::getName)
                .toArray(String[]::new);
    }

    private ParameterRobustnessAnalysisResponse.TopCandidateResponse candidateResponse(int rank) {
        return new ParameterRobustnessAnalysisResponse.TopCandidateResponse(
                rank, 5, 20, 6, 10, 5, 8, -2, 80.0, null);
    }

    private ParameterRobustnessAnalysisResponse response(
            boolean available,
            List<ParameterRobustnessAnalysisResponse.TopCandidateResponse> candidates
    ) {
        return new ParameterRobustnessAnalysisResponse(
                available, null, ParameterStabilityGrade.MIXED, "reason", 7_830,
                IS_START, IS_END, OOS_START, OOS_END, candidates, null
        );
    }

    private ParameterRobustnessAnalysisResponse unavailableResponse(
            String reason,
            ParameterStabilityGrade grade,
            String assessment
    ) {
        return new ParameterRobustnessAnalysisResponse(
                false, reason, grade, assessment, 0,
                null, null, null, null, List.of(), null
        );
    }

    private record Fixture(
            ParameterRobustnessAnalysisPipelineResult pipelineResult,
            ParameterGridSearchResult gridSearchResult,
            ParameterNeighborhoodAnalysisResult neighborhoodResult
    ) {
    }
}
