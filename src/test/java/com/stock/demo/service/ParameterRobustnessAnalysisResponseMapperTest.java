package com.stock.demo.service;

import com.stock.demo.model.FrozenParameterPerformanceComparison;
import com.stock.demo.model.ParameterCandidateEvaluation;
import com.stock.demo.model.ParameterGridSearchResult;
import com.stock.demo.model.ParameterPerformanceComparisonResult;
import com.stock.demo.model.ParameterRobustnessAnalysisPipelineResult;
import com.stock.demo.model.ParameterRobustnessAnalysisResponse;
import com.stock.demo.model.ParameterStabilityAssessmentResult;
import com.stock.demo.model.ParameterStabilityGrade;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ParameterRobustnessAnalysisResponseMapperTest {

    private final ParameterRobustnessAnalysisResponseMapper mapper =
            new ParameterRobustnessAnalysisResponseMapper();

    @Test
    void rejectsNullPipelineInput() {
        assertThrows(IllegalArgumentException.class, () -> mapper.map(null));
    }

    @Test
    void mapsCompactAvailableResponseAndRankOneHistoricalReferenceWithoutRounding() {
        FrozenParameterPerformanceComparison comparison = comparison(
                18,
                36,
                62.77773789950791,
                1.1255875047648578
        );

        ParameterRobustnessAnalysisResponse response = mapper.map(availablePipeline(
                ParameterStabilityGrade.INSUFFICIENT,
                "INSUFFICIENT_OUT_OF_SAMPLE_TRADES",
                7_830,
                comparison
        ));

        assertTrue(response.available());
        assertNull(response.unavailableReason());
        assertEquals(7_830, response.testedCombinations());
        assertEquals(ParameterStabilityGrade.INSUFFICIENT, response.stabilityGrade());
        assertEquals("INSUFFICIENT_OUT_OF_SAMPLE_TRADES", response.assessmentReason());
        assertEquals(18, response.historicalReference().shortPeriod());
        assertEquals(36, response.historicalReference().longPeriod());
        assertEquals(62.77773789950791, response.historicalReference().inSampleGrossTotalReturn());
        assertEquals(1.1255875047648578, response.historicalReference().outOfSampleGrossTotalReturn());
        assertEquals(
                1.1255875047648578 - 62.77773789950791,
                response.historicalReference().grossTotalReturnChangePercentagePoints()
        );
    }

    @Test
    void mapsEverySupportedStabilityGrade() {
        for (ParameterStabilityGrade grade : ParameterStabilityGrade.values()) {
            ParameterRobustnessAnalysisResponse response = mapper.map(availablePipeline(
                    grade,
                    reasonFor(grade),
                    7_830,
                    comparison(18, 36, 20.0, 10.0)
            ));
            assertEquals(grade, response.stabilityGrade());
        }
    }

    @Test
    void mapsUnavailableResponseWithoutHistoricalEvidence() {
        ParameterRobustnessAnalysisPipelineResult pipeline = mock(ParameterRobustnessAnalysisPipelineResult.class);
        ParameterGridSearchResult grid = mock(ParameterGridSearchResult.class);
        ParameterStabilityAssessmentResult stability = mock(ParameterStabilityAssessmentResult.class);
        ParameterPerformanceComparisonResult performance = mock(ParameterPerformanceComparisonResult.class);
        when(pipeline.available()).thenReturn(false);
        when(pipeline.unavailableReason()).thenReturn("NO_ELIGIBLE_PARAMETER_COMBINATIONS");
        when(pipeline.gridSearchResult()).thenReturn(grid);
        when(pipeline.stabilityAssessmentResult()).thenReturn(stability);
        when(pipeline.performanceComparisonResult()).thenReturn(performance);
        when(grid.testedCombinations()).thenReturn(7_830);
        when(stability.grade()).thenReturn(null);
        when(stability.assessmentReason()).thenReturn(null);
        when(performance.comparison()).thenReturn(null);

        ParameterRobustnessAnalysisResponse response = mapper.map(pipeline);

        assertFalse(response.available());
        assertEquals("NO_ELIGIBLE_PARAMETER_COMBINATIONS", response.unavailableReason());
        assertEquals(7_830, response.testedCombinations());
        assertNull(response.stabilityGrade());
        assertNull(response.assessmentReason());
        assertNull(response.historicalReference());
    }

    @Test
    void responseRecordContainsOnlyTheCompactContract() {
        assertArrayEquals(
                new String[]{
                        "available",
                        "unavailableReason",
                        "testedCombinations",
                        "stabilityGrade",
                        "assessmentReason",
                        "historicalReference"
                },
                Arrays.stream(ParameterRobustnessAnalysisResponse.class.getRecordComponents())
                        .map(component -> component.getName())
                        .toArray(String[]::new)
        );
        assertArrayEquals(
                new String[]{
                        "shortPeriod",
                        "longPeriod",
                        "inSampleGrossTotalReturn",
                        "outOfSampleGrossTotalReturn",
                        "grossTotalReturnChangePercentagePoints"
                },
                Arrays.stream(ParameterRobustnessAnalysisResponse.HistoricalReference.class.getRecordComponents())
                        .map(component -> component.getName())
                        .toArray(String[]::new)
        );
    }

    @Test
    void compactResponseDoesNotExposeOldTopFiveDatesRetentionTradesOrNeighborhoodFields() {
        Set<String> responseFields = Arrays.stream(ParameterRobustnessAnalysisResponse.class.getRecordComponents())
                .map(component -> component.getName())
                .collect(Collectors.toSet());
        Set<String> referenceFields = Arrays.stream(
                        ParameterRobustnessAnalysisResponse.HistoricalReference.class.getRecordComponents())
                .map(component -> component.getName())
                .collect(Collectors.toSet());

        assertFalse(responseFields.contains("topCandidates"));
        assertFalse(responseFields.contains("neighborhood"));
        assertFalse(responseFields.contains("inSampleStartDate"));
        assertFalse(responseFields.contains("inSampleEndDate"));
        assertFalse(responseFields.contains("outOfSampleStartDate"));
        assertFalse(responseFields.contains("outOfSampleEndDate"));
        assertFalse(referenceFields.contains("rank"));
        assertFalse(referenceFields.contains("inSampleCompletedTrades"));
        assertFalse(referenceFields.contains("outOfSampleCompletedTrades"));
        assertFalse(referenceFields.contains("performanceRetentionPercentage"));
        assertFalse(referenceFields.contains("retentionUnavailableReason"));
    }

    @Test
    void availableResponseRequiresGradeReasonAndHistoricalReference() {
        ParameterRobustnessAnalysisResponse.HistoricalReference reference =
                new ParameterRobustnessAnalysisResponse.HistoricalReference(18, 36, 10.0, 5.0, -5.0);

        assertThrows(IllegalArgumentException.class, () ->
                new ParameterRobustnessAnalysisResponse(true, null, 7_830, null, "REASON", reference));
        assertThrows(IllegalArgumentException.class, () ->
                new ParameterRobustnessAnalysisResponse(
                        true, null, 7_830, ParameterStabilityGrade.MIXED, null, reference));
        assertThrows(IllegalArgumentException.class, () ->
                new ParameterRobustnessAnalysisResponse(
                        true, null, 7_830, ParameterStabilityGrade.MIXED, "REASON", null));
    }

    @Test
    void unavailableResponseRequiresReasonAndRejectsStabilityEvidence() {
        ParameterRobustnessAnalysisResponse.HistoricalReference reference =
                new ParameterRobustnessAnalysisResponse.HistoricalReference(18, 36, 10.0, 5.0, -5.0);

        assertThrows(IllegalArgumentException.class, () ->
                new ParameterRobustnessAnalysisResponse(false, null, 0, null, null, null));
        assertThrows(IllegalArgumentException.class, () ->
                new ParameterRobustnessAnalysisResponse(
                        false, "UNAVAILABLE", 0, ParameterStabilityGrade.MIXED, "REASON", reference));
    }

    @Test
    void responseRejectsNegativeTestedCombinationCount() {
        assertThrows(IllegalArgumentException.class, () ->
                new ParameterRobustnessAnalysisResponse(false, "UNAVAILABLE", -1, null, null, null));
    }

    private ParameterRobustnessAnalysisPipelineResult availablePipeline(
            ParameterStabilityGrade grade,
            String reason,
            int testedCombinations,
            FrozenParameterPerformanceComparison comparison
    ) {
        ParameterRobustnessAnalysisPipelineResult pipeline = mock(ParameterRobustnessAnalysisPipelineResult.class);
        ParameterGridSearchResult grid = mock(ParameterGridSearchResult.class);
        ParameterStabilityAssessmentResult stability = mock(ParameterStabilityAssessmentResult.class);
        ParameterPerformanceComparisonResult performance = mock(ParameterPerformanceComparisonResult.class);
        when(pipeline.available()).thenReturn(true);
        when(pipeline.unavailableReason()).thenReturn(null);
        when(pipeline.gridSearchResult()).thenReturn(grid);
        when(pipeline.stabilityAssessmentResult()).thenReturn(stability);
        when(pipeline.performanceComparisonResult()).thenReturn(performance);
        when(grid.testedCombinations()).thenReturn(testedCombinations);
        when(stability.grade()).thenReturn(grade);
        when(stability.assessmentReason()).thenReturn(reason);
        when(performance.comparison()).thenReturn(comparison);
        return pipeline;
    }

    private FrozenParameterPerformanceComparison comparison(
            int shortPeriod,
            int longPeriod,
            double inSampleReturn,
            double outOfSampleReturn
    ) {
        ParameterCandidateEvaluation inSample = candidate(shortPeriod, longPeriod, 8, inSampleReturn);
        ParameterCandidateEvaluation outOfSample = candidate(shortPeriod, longPeriod, 5, outOfSampleReturn);
        double change = outOfSampleReturn - inSampleReturn;
        Double retention = inSampleReturn > 0 ? outOfSampleReturn / inSampleReturn * 100.0 : null;
        String retentionReason = inSampleReturn > 0
                ? null
                : FrozenParameterPerformanceComparison.NON_POSITIVE_IN_SAMPLE_GROSS_RETURN;
        return new FrozenParameterPerformanceComparison(
                1,
                inSample,
                outOfSample,
                change,
                retention,
                retentionReason
        );
    }

    private ParameterCandidateEvaluation candidate(
            int shortPeriod,
            int longPeriod,
            int trades,
            double grossReturn
    ) {
        return new ParameterCandidateEvaluation(
                shortPeriod,
                longPeriod,
                trades,
                50.0,
                1.0,
                grossReturn,
                10.0,
                -5.0
        );
    }

    private String reasonFor(ParameterStabilityGrade grade) {
        return switch (grade) {
            case MORE_STABLE -> "CONSISTENT_HISTORICAL_STABILITY_EVIDENCE";
            case MIXED -> "MIXED_HISTORICAL_STABILITY_EVIDENCE";
            case FRAGILE -> "LOW_PERFORMANCE_RETENTION";
            case INSUFFICIENT -> "INSUFFICIENT_OUT_OF_SAMPLE_TRADES";
        };
    }
}
