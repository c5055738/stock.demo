package com.stock.demo.service;

import com.stock.demo.model.ParameterCandidateEvaluation;
import com.stock.demo.model.ParameterCandidateRankingResult;
import com.stock.demo.model.ParameterGridSearchResult;
import com.stock.demo.model.ParameterNeighborhoodAnalysisResult;
import com.stock.demo.model.ParameterOutOfSampleEvaluationResult;
import com.stock.demo.model.ParameterPerformanceComparisonResult;
import com.stock.demo.model.ParameterRobustnessAnalysisPipelineResult;
import com.stock.demo.model.ParameterStabilityAssessmentResult;
import com.stock.demo.model.ParameterStabilityGrade;
import com.stock.demo.model.RankedParameterCandidate;
import com.stock.demo.model.StockData;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.same;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class ParameterRobustnessAnalysisPipelineServiceTest {

    @Test
    void rejectsNullSequentialGridSearchDependency() {
        Dependencies dependencies = dependencies();
        assertThrows(NullPointerException.class, () -> service(
                null,
                dependencies.rankingService,
                dependencies.outOfSampleService,
                dependencies.comparisonService,
                dependencies.neighborhoodService,
                dependencies.stabilityService
        ));
    }

    @Test
    void rejectsNullRankingDependency() {
        Dependencies dependencies = dependencies();
        assertThrows(NullPointerException.class, () -> service(
                dependencies.gridSearchService,
                null,
                dependencies.outOfSampleService,
                dependencies.comparisonService,
                dependencies.neighborhoodService,
                dependencies.stabilityService
        ));
    }

    @Test
    void rejectsNullOutOfSampleDependency() {
        Dependencies dependencies = dependencies();
        assertThrows(NullPointerException.class, () -> service(
                dependencies.gridSearchService,
                dependencies.rankingService,
                null,
                dependencies.comparisonService,
                dependencies.neighborhoodService,
                dependencies.stabilityService
        ));
    }

    @Test
    void rejectsNullComparisonDependency() {
        Dependencies dependencies = dependencies();
        assertThrows(NullPointerException.class, () -> service(
                dependencies.gridSearchService,
                dependencies.rankingService,
                dependencies.outOfSampleService,
                null,
                dependencies.neighborhoodService,
                dependencies.stabilityService
        ));
    }

    @Test
    void rejectsNullNeighborhoodDependency() {
        Dependencies dependencies = dependencies();
        assertThrows(NullPointerException.class, () -> service(
                dependencies.gridSearchService,
                dependencies.rankingService,
                dependencies.outOfSampleService,
                dependencies.comparisonService,
                null,
                dependencies.stabilityService
        ));
    }

    @Test
    void rejectsNullStabilityDependency() {
        Dependencies dependencies = dependencies();
        assertThrows(NullPointerException.class, () -> service(
                dependencies.gridSearchService,
                dependencies.rankingService,
                dependencies.outOfSampleService,
                dependencies.comparisonService,
                dependencies.neighborhoodService,
                null
        ));
    }

    @Test
    void publicMethodHasExactStepThirteenInputParameterList() throws NoSuchMethodException {
        Method method = ParameterRobustnessAnalysisPipelineService.class
                .getDeclaredMethod("analyze", List.class);

        assertArrayEquals(new Class<?>[]{List.class}, method.getParameterTypes());
        assertEquals("java.util.List<com.stock.demo.model.StockData>",
                method.getGenericParameterTypes()[0].getTypeName());
    }

    @Test
    void stepThirteenReceivesExactOriginalInputArgument() {
        PipelineRun run = availableRun(ParameterStabilityGrade.MORE_STABLE);

        run.service.analyze(run.input);

        verify(run.dependencies.gridSearchService).search(same(run.input));
    }

    @Test
    void stepThirteenIsCalledExactlyOnce() {
        PipelineRun run = availableRun(ParameterStabilityGrade.MORE_STABLE);
        run.service.analyze(run.input);
        verify(run.dependencies.gridSearchService, times(1)).search(run.input);
    }

    @Test
    void stepFourteenIsCalledExactlyOnce() {
        PipelineRun run = availableRun(ParameterStabilityGrade.MORE_STABLE);
        run.service.analyze(run.input);
        verify(run.dependencies.rankingService, times(1)).rank(run.results.gridSearchResult);
    }

    @Test
    void stepFifteenIsCalledExactlyOnce() {
        PipelineRun run = availableRun(ParameterStabilityGrade.MORE_STABLE);
        run.service.analyze(run.input);
        verify(run.dependencies.outOfSampleService, times(1))
                .evaluate(run.input, run.results.rankingResult);
    }

    @Test
    void stepSixteenIsCalledExactlyOnce() {
        PipelineRun run = availableRun(ParameterStabilityGrade.MORE_STABLE);
        run.service.analyze(run.input);
        verify(run.dependencies.comparisonService, times(1))
                .compare(run.results.outOfSampleResult);
    }

    @Test
    void stepSeventeenIsCalledExactlyOnce() {
        PipelineRun run = availableRun(ParameterStabilityGrade.MORE_STABLE);
        run.service.analyze(run.input);
        verify(run.dependencies.neighborhoodService, times(1))
                .analyze(run.results.gridSearchResult, run.results.comparisonResult);
    }

    @Test
    void stepEighteenIsCalledExactlyOnce() {
        PipelineRun run = availableRun(ParameterStabilityGrade.MORE_STABLE);
        run.service.analyze(run.input);
        verify(run.dependencies.stabilityService, times(1))
                .assess(run.results.comparisonResult, run.results.neighborhoodResult);
    }

    @Test
    void servicesAreInvokedInExactStepThirteenToEighteenOrder() {
        PipelineRun run = availableRun(ParameterStabilityGrade.MORE_STABLE);

        run.service.analyze(run.input);

        InOrder order = inOrder(
                run.dependencies.gridSearchService,
                run.dependencies.rankingService,
                run.dependencies.outOfSampleService,
                run.dependencies.comparisonService,
                run.dependencies.neighborhoodService,
                run.dependencies.stabilityService
        );
        order.verify(run.dependencies.gridSearchService).search(run.input);
        order.verify(run.dependencies.rankingService).rank(run.results.gridSearchResult);
        order.verify(run.dependencies.outOfSampleService)
                .evaluate(run.input, run.results.rankingResult);
        order.verify(run.dependencies.comparisonService).compare(run.results.outOfSampleResult);
        order.verify(run.dependencies.neighborhoodService)
                .analyze(run.results.gridSearchResult, run.results.comparisonResult);
        order.verify(run.dependencies.stabilityService)
                .assess(run.results.comparisonResult, run.results.neighborhoodResult);
    }

    @Test
    void exactStepThirteenResultIsForwardedToRanking() {
        PipelineRun run = availableRun(ParameterStabilityGrade.MORE_STABLE);
        run.service.analyze(run.input);
        verify(run.dependencies.rankingService).rank(same(run.results.gridSearchResult));
    }

    @Test
    void exactStepFourteenResultIsForwardedToOutOfSampleEvaluation() {
        PipelineRun run = availableRun(ParameterStabilityGrade.MORE_STABLE);
        run.service.analyze(run.input);
        verify(run.dependencies.outOfSampleService)
                .evaluate(same(run.input), same(run.results.rankingResult));
    }

    @Test
    void exactStepFifteenResultIsForwardedToPerformanceComparison() {
        PipelineRun run = availableRun(ParameterStabilityGrade.MORE_STABLE);
        run.service.analyze(run.input);
        verify(run.dependencies.comparisonService).compare(same(run.results.outOfSampleResult));
    }

    @Test
    void exactStepSixteenResultIsForwardedToNeighborhoodAnalysis() {
        PipelineRun run = availableRun(ParameterStabilityGrade.MORE_STABLE);
        run.service.analyze(run.input);
        verify(run.dependencies.neighborhoodService)
                .analyze(same(run.results.gridSearchResult), same(run.results.comparisonResult));
    }

    @Test
    void exactStepThirteenResultIsForwardedToNeighborhoodAnalysis() {
        PipelineRun run = availableRun(ParameterStabilityGrade.MORE_STABLE);
        run.service.analyze(run.input);
        verify(run.dependencies.neighborhoodService)
                .analyze(same(run.results.gridSearchResult), same(run.results.comparisonResult));
    }

    @Test
    void exactStepSixteenResultIsForwardedToStabilityAssessment() {
        PipelineRun run = availableRun(ParameterStabilityGrade.MORE_STABLE);
        run.service.analyze(run.input);
        verify(run.dependencies.stabilityService)
                .assess(same(run.results.comparisonResult), same(run.results.neighborhoodResult));
    }

    @Test
    void exactStepSeventeenResultIsForwardedToStabilityAssessment() {
        PipelineRun run = availableRun(ParameterStabilityGrade.MORE_STABLE);
        run.service.analyze(run.input);
        verify(run.dependencies.stabilityService)
                .assess(same(run.results.comparisonResult), same(run.results.neighborhoodResult));
    }

    @Test
    void aggregatePreservesExactStepThirteenResult() {
        PipelineRun run = availableRun(ParameterStabilityGrade.MORE_STABLE);
        assertSame(run.results.gridSearchResult, run.service.analyze(run.input).gridSearchResult());
    }

    @Test
    void aggregatePreservesExactStepFourteenResult() {
        PipelineRun run = availableRun(ParameterStabilityGrade.MORE_STABLE);
        assertSame(run.results.rankingResult, run.service.analyze(run.input).rankingResult());
    }

    @Test
    void aggregatePreservesExactStepFifteenResult() {
        PipelineRun run = availableRun(ParameterStabilityGrade.MORE_STABLE);
        assertSame(run.results.outOfSampleResult,
                run.service.analyze(run.input).outOfSampleEvaluationResult());
    }

    @Test
    void aggregatePreservesExactStepSixteenResult() {
        PipelineRun run = availableRun(ParameterStabilityGrade.MORE_STABLE);
        assertSame(run.results.comparisonResult,
                run.service.analyze(run.input).performanceComparisonResult());
    }

    @Test
    void aggregatePreservesExactStepSeventeenResult() {
        PipelineRun run = availableRun(ParameterStabilityGrade.MORE_STABLE);
        assertSame(run.results.neighborhoodResult,
                run.service.analyze(run.input).neighborhoodAnalysisResult());
    }

    @Test
    void aggregatePreservesExactStepEighteenResult() {
        PipelineRun run = availableRun(ParameterStabilityGrade.MORE_STABLE);
        assertSame(run.results.stabilityResult,
                run.service.analyze(run.input).stabilityAssessmentResult());
    }

    @Test
    void availableStepEighteenProducesAvailablePipeline() {
        PipelineRun run = availableRun(ParameterStabilityGrade.FRAGILE);
        assertTrue(run.service.analyze(run.input).available());
    }

    @Test
    void availablePipelineHasNullUnavailableReason() {
        PipelineRun run = availableRun(ParameterStabilityGrade.MIXED);
        assertNull(run.service.analyze(run.input).unavailableReason());
    }

    @Test
    void insufficientStepEighteenStillProducesAvailablePipeline() {
        PipelineRun run = availableRun(ParameterStabilityGrade.INSUFFICIENT);
        ParameterRobustnessAnalysisPipelineResult result = run.service.analyze(run.input);
        assertTrue(result.available());
        assertSame(run.results.stabilityResult, result.stabilityAssessmentResult());
    }

    @Test
    void unavailableStepEighteenProducesUnavailablePipeline() {
        PipelineRun run = unavailableRun("SOURCE_UNAVAILABLE");
        assertFalse(run.service.analyze(run.input).available());
    }

    @Test
    void finalUnavailableReasonIsPropagatedUnchanged() {
        PipelineRun run = unavailableRun("EXACT_UPSTREAM_REASON");
        assertEquals("EXACT_UPSTREAM_REASON", run.service.analyze(run.input).unavailableReason());
    }

    @Test
    void earlierUnavailableReasonsAreNotRewritten() {
        PipelineRun run = unavailableRun("GRID_SOURCE_UNAVAILABLE");
        when(run.results.gridSearchResult.available()).thenReturn(false);
        when(run.results.gridSearchResult.unavailableReason()).thenReturn("GRID_SOURCE_UNAVAILABLE");

        ParameterRobustnessAnalysisPipelineResult result = run.service.analyze(run.input);

        assertEquals("GRID_SOURCE_UNAVAILABLE", result.unavailableReason());
    }

    @Test
    void unavailableEarlierResultDoesNotSkipSupportedLaterStages() {
        PipelineRun run = unavailableRun("PROPAGATED_REASON");
        when(run.results.gridSearchResult.available()).thenReturn(false);

        run.service.analyze(run.input);

        verify(run.dependencies.gridSearchService).search(run.input);
        verify(run.dependencies.rankingService).rank(run.results.gridSearchResult);
        verify(run.dependencies.outOfSampleService).evaluate(run.input, run.results.rankingResult);
        verify(run.dependencies.comparisonService).compare(run.results.outOfSampleResult);
        verify(run.dependencies.neighborhoodService)
                .analyze(run.results.gridSearchResult, run.results.comparisonResult);
        verify(run.dependencies.stabilityService)
                .assess(run.results.comparisonResult, run.results.neighborhoodResult);
    }

    @Test
    void stepThirteenExceptionPropagatesUnchanged() {
        PipelineRun run = availableRun(ParameterStabilityGrade.MORE_STABLE);
        RuntimeException failure = new IllegalStateException("STEP_13_FAILURE");
        when(run.dependencies.gridSearchService.search(run.input)).thenThrow(failure);
        assertSame(failure, assertThrows(RuntimeException.class, () -> run.service.analyze(run.input)));
    }

    @Test
    void stepFourteenExceptionPropagatesUnchanged() {
        PipelineRun run = availableRun(ParameterStabilityGrade.MORE_STABLE);
        RuntimeException failure = new IllegalStateException("STEP_14_FAILURE");
        when(run.dependencies.rankingService.rank(run.results.gridSearchResult)).thenThrow(failure);
        assertSame(failure, assertThrows(RuntimeException.class, () -> run.service.analyze(run.input)));
    }

    @Test
    void stepFifteenExceptionPropagatesUnchanged() {
        PipelineRun run = availableRun(ParameterStabilityGrade.MORE_STABLE);
        RuntimeException failure = new IllegalStateException("STEP_15_FAILURE");
        when(run.dependencies.outOfSampleService.evaluate(run.input, run.results.rankingResult))
                .thenThrow(failure);
        assertSame(failure, assertThrows(RuntimeException.class, () -> run.service.analyze(run.input)));
    }

    @Test
    void stepSixteenExceptionPropagatesUnchanged() {
        PipelineRun run = availableRun(ParameterStabilityGrade.MORE_STABLE);
        RuntimeException failure = new IllegalStateException("STEP_16_FAILURE");
        when(run.dependencies.comparisonService.compare(run.results.outOfSampleResult)).thenThrow(failure);
        assertSame(failure, assertThrows(RuntimeException.class, () -> run.service.analyze(run.input)));
    }

    @Test
    void stepSeventeenExceptionPropagatesUnchanged() {
        PipelineRun run = availableRun(ParameterStabilityGrade.MORE_STABLE);
        RuntimeException failure = new IllegalStateException("STEP_17_FAILURE");
        when(run.dependencies.neighborhoodService.analyze(
                run.results.gridSearchResult, run.results.comparisonResult)).thenThrow(failure);
        assertSame(failure, assertThrows(RuntimeException.class, () -> run.service.analyze(run.input)));
    }

    @Test
    void stepEighteenExceptionPropagatesUnchanged() {
        PipelineRun run = availableRun(ParameterStabilityGrade.MORE_STABLE);
        RuntimeException failure = new IllegalStateException("STEP_18_FAILURE");
        when(run.dependencies.stabilityService.assess(
                run.results.comparisonResult, run.results.neighborhoodResult)).thenThrow(failure);
        assertSame(failure, assertThrows(RuntimeException.class, () -> run.service.analyze(run.input)));
    }

    @Test
    void failedStagePreventsSubsequentStagesFromBeingInvoked() {
        PipelineRun run = availableRun(ParameterStabilityGrade.MORE_STABLE);
        when(run.dependencies.outOfSampleService.evaluate(run.input, run.results.rankingResult))
                .thenThrow(new IllegalStateException("STOP"));

        assertThrows(IllegalStateException.class, () -> run.service.analyze(run.input));

        verifyNoInteractions(
                run.dependencies.comparisonService,
                run.dependencies.neighborhoodService,
                run.dependencies.stabilityService
        );
    }

    @Test
    void completedEarlierStageIsNotInvokedAgainAfterLaterException() {
        PipelineRun run = availableRun(ParameterStabilityGrade.MORE_STABLE);
        when(run.dependencies.stabilityService.assess(
                run.results.comparisonResult, run.results.neighborhoodResult))
                .thenThrow(new IllegalStateException("LATE_FAILURE"));

        assertThrows(IllegalStateException.class, () -> run.service.analyze(run.input));

        verify(run.dependencies.gridSearchService, times(1)).search(run.input);
        verify(run.dependencies.rankingService, times(1)).rank(run.results.gridSearchResult);
        verify(run.dependencies.outOfSampleService, times(1))
                .evaluate(run.input, run.results.rankingResult);
        verify(run.dependencies.comparisonService, times(1)).compare(run.results.outOfSampleResult);
        verify(run.dependencies.neighborhoodService, times(1))
                .analyze(run.results.gridSearchResult, run.results.comparisonResult);
    }

    @Test
    void repeatedCallsWithIdenticalInputsAndOutputsProduceEqualResults() {
        PipelineRun run = availableRun(ParameterStabilityGrade.MORE_STABLE);
        assertEquals(run.service.analyze(run.input), run.service.analyze(run.input));
    }

    @Test
    void aggregateRejectsNullGridSearchResult() {
        StageResults results = availableResults(ParameterStabilityGrade.MORE_STABLE);
        assertThrows(IllegalArgumentException.class, () -> aggregate(
                true, null, null, results.rankingResult, results.outOfSampleResult,
                results.comparisonResult, results.neighborhoodResult, results.stabilityResult
        ));
    }

    @Test
    void aggregateRejectsNullRankingResult() {
        StageResults results = availableResults(ParameterStabilityGrade.MORE_STABLE);
        assertThrows(IllegalArgumentException.class, () -> aggregate(
                true, null, results.gridSearchResult, null, results.outOfSampleResult,
                results.comparisonResult, results.neighborhoodResult, results.stabilityResult
        ));
    }

    @Test
    void aggregateRejectsNullOutOfSampleResult() {
        StageResults results = availableResults(ParameterStabilityGrade.MORE_STABLE);
        assertThrows(IllegalArgumentException.class, () -> aggregate(
                true, null, results.gridSearchResult, results.rankingResult, null,
                results.comparisonResult, results.neighborhoodResult, results.stabilityResult
        ));
    }

    @Test
    void aggregateRejectsNullComparisonResult() {
        StageResults results = availableResults(ParameterStabilityGrade.MORE_STABLE);
        assertThrows(IllegalArgumentException.class, () -> aggregate(
                true, null, results.gridSearchResult, results.rankingResult, results.outOfSampleResult,
                null, results.neighborhoodResult, results.stabilityResult
        ));
    }

    @Test
    void aggregateRejectsNullNeighborhoodResult() {
        StageResults results = availableResults(ParameterStabilityGrade.MORE_STABLE);
        assertThrows(IllegalArgumentException.class, () -> aggregate(
                true, null, results.gridSearchResult, results.rankingResult, results.outOfSampleResult,
                results.comparisonResult, null, results.stabilityResult
        ));
    }

    @Test
    void aggregateRejectsNullStabilityResult() {
        StageResults results = availableResults(ParameterStabilityGrade.MORE_STABLE);
        assertThrows(IllegalArgumentException.class, () -> aggregate(
                true, null, results.gridSearchResult, results.rankingResult, results.outOfSampleResult,
                results.comparisonResult, results.neighborhoodResult, null
        ));
    }

    @Test
    void aggregateRejectsAvailableStateMismatch() {
        StageResults results = availableResults(ParameterStabilityGrade.MORE_STABLE);
        assertThrows(IllegalArgumentException.class, () -> aggregate(
                false, "MISMATCH", results
        ));
    }

    @Test
    void aggregateRejectsUnavailableStateMismatch() {
        StageResults results = unavailableResults("UNAVAILABLE");
        assertThrows(IllegalArgumentException.class, () -> aggregate(true, null, results));
    }

    @Test
    void aggregateRejectsBlankUnavailableReason() {
        StageResults results = unavailableResults(" ");
        assertThrows(IllegalArgumentException.class, () -> aggregate(false, " ", results));
    }

    @Test
    void aggregateRejectsUnavailableReasonDifferentFromStepEighteen() {
        StageResults results = unavailableResults("STEP_18_REASON");
        assertThrows(IllegalArgumentException.class,
                () -> aggregate(false, "DIFFERENT_REASON", results));
    }

    @Test
    void aggregateAcceptsInsufficientStepEighteenAsAvailable() {
        StageResults results = availableResults(ParameterStabilityGrade.INSUFFICIENT);
        ParameterRobustnessAnalysisPipelineResult aggregate = aggregate(true, null, results);
        assertTrue(aggregate.available());
        assertEquals(ParameterStabilityGrade.INSUFFICIENT, results.stabilityResult.grade());
    }

    @Test
    void fullGridAndRankOneEvidenceAreNotModified() {
        PipelineRun run = availableRun(ParameterStabilityGrade.MORE_STABLE);
        List<ParameterCandidateEvaluation> candidates = new ArrayList<>();
        RankedParameterCandidate topRankedCandidate = mock(RankedParameterCandidate.class);
        when(run.results.gridSearchResult.candidates()).thenReturn(candidates);
        when(run.results.rankingResult.topRankedCandidate()).thenReturn(topRankedCandidate);

        run.service.analyze(run.input);

        assertTrue(candidates.isEmpty());
        assertSame(topRankedCandidate, run.results.rankingResult.topRankedCandidate());
    }

    @Test
    void pipelineContainsNoFinancialThresholdDependencies() {
        List<Class<?>> fieldTypes = Arrays.stream(
                        ParameterRobustnessAnalysisPipelineService.class.getDeclaredFields())
                .map(Field::getType)
                .toList();

        assertEquals(List.of(
                SequentialParameterGridSearchService.class,
                ParameterCandidateRankingService.class,
                TopRankedParameterOutOfSampleEvaluationService.class,
                TopRankedParameterPerformanceComparisonService.class,
                TopRankedParameterNeighborhoodAnalysisService.class,
                TopRankedParameterStabilityAssessmentService.class
        ), fieldTypes);
    }

    @Test
    void pipelineContainsNoParallelAsyncOrMutableStaticState() {
        for (Field field : ParameterRobustnessAnalysisPipelineService.class.getDeclaredFields()) {
            assertTrue(Modifier.isPrivate(field.getModifiers()));
            assertTrue(Modifier.isFinal(field.getModifiers()));
            assertFalse(Modifier.isStatic(field.getModifiers()));
        }
    }

    @Test
    void pipelineIntroducesNoAdditionalPublicOverload() {
        List<Method> publicDeclaredMethods = Arrays.stream(
                        ParameterRobustnessAnalysisPipelineService.class.getDeclaredMethods())
                .filter(method -> Modifier.isPublic(method.getModifiers()))
                .toList();

        assertEquals(1, publicDeclaredMethods.size());
        assertEquals("analyze", publicDeclaredMethods.get(0).getName());
    }

    @Test
    void aggregateRecordContainsExactlySpecifiedComponents() {
        assertArrayEquals(
                new String[]{
                        "available",
                        "unavailableReason",
                        "gridSearchResult",
                        "rankingResult",
                        "outOfSampleEvaluationResult",
                        "performanceComparisonResult",
                        "neighborhoodAnalysisResult",
                        "stabilityAssessmentResult"
                },
                Arrays.stream(ParameterRobustnessAnalysisPipelineResult.class.getRecordComponents())
                        .map(component -> component.getName())
                        .toArray(String[]::new)
        );
    }

    private static PipelineRun availableRun(ParameterStabilityGrade grade) {
        Dependencies dependencies = dependencies();
        StageResults results = availableResults(grade);
        List<StockData> input = new ArrayList<>();
        stubPipeline(dependencies, input, results);
        return new PipelineRun(service(dependencies), dependencies, results, input);
    }

    private static PipelineRun unavailableRun(String reason) {
        Dependencies dependencies = dependencies();
        StageResults results = unavailableResults(reason);
        List<StockData> input = new ArrayList<>();
        stubPipeline(dependencies, input, results);
        return new PipelineRun(service(dependencies), dependencies, results, input);
    }

    private static void stubPipeline(Dependencies dependencies,
                                     List<StockData> input,
                                     StageResults results) {
        when(dependencies.gridSearchService.search(input)).thenReturn(results.gridSearchResult);
        when(dependencies.rankingService.rank(results.gridSearchResult))
                .thenReturn(results.rankingResult);
        when(dependencies.outOfSampleService.evaluate(input, results.rankingResult))
                .thenReturn(results.outOfSampleResult);
        when(dependencies.comparisonService.compare(results.outOfSampleResult))
                .thenReturn(results.comparisonResult);
        when(dependencies.neighborhoodService.analyze(
                results.gridSearchResult, results.comparisonResult))
                .thenReturn(results.neighborhoodResult);
        when(dependencies.stabilityService.assess(
                results.comparisonResult, results.neighborhoodResult))
                .thenReturn(results.stabilityResult);
    }

    private static StageResults availableResults(ParameterStabilityGrade grade) {
        ParameterStabilityAssessmentResult stability = mock(ParameterStabilityAssessmentResult.class);
        when(stability.available()).thenReturn(true);
        when(stability.unavailableReason()).thenReturn(null);
        when(stability.grade()).thenReturn(grade);
        return stageResults(stability);
    }

    private static StageResults unavailableResults(String reason) {
        ParameterStabilityAssessmentResult stability = mock(ParameterStabilityAssessmentResult.class);
        when(stability.available()).thenReturn(false);
        when(stability.unavailableReason()).thenReturn(reason);
        return stageResults(stability);
    }

    private static StageResults stageResults(ParameterStabilityAssessmentResult stability) {
        return new StageResults(
                mock(ParameterGridSearchResult.class),
                mock(ParameterCandidateRankingResult.class),
                mock(ParameterOutOfSampleEvaluationResult.class),
                mock(ParameterPerformanceComparisonResult.class),
                mock(ParameterNeighborhoodAnalysisResult.class),
                stability
        );
    }

    private static Dependencies dependencies() {
        return new Dependencies(
                mock(SequentialParameterGridSearchService.class),
                mock(ParameterCandidateRankingService.class),
                mock(TopRankedParameterOutOfSampleEvaluationService.class),
                mock(TopRankedParameterPerformanceComparisonService.class),
                mock(TopRankedParameterNeighborhoodAnalysisService.class),
                mock(TopRankedParameterStabilityAssessmentService.class)
        );
    }

    private static ParameterRobustnessAnalysisPipelineService service(Dependencies dependencies) {
        return service(
                dependencies.gridSearchService,
                dependencies.rankingService,
                dependencies.outOfSampleService,
                dependencies.comparisonService,
                dependencies.neighborhoodService,
                dependencies.stabilityService
        );
    }

    private static ParameterRobustnessAnalysisPipelineService service(
            SequentialParameterGridSearchService gridSearchService,
            ParameterCandidateRankingService rankingService,
            TopRankedParameterOutOfSampleEvaluationService outOfSampleService,
            TopRankedParameterPerformanceComparisonService comparisonService,
            TopRankedParameterNeighborhoodAnalysisService neighborhoodService,
            TopRankedParameterStabilityAssessmentService stabilityService
    ) {
        return new ParameterRobustnessAnalysisPipelineService(
                gridSearchService,
                rankingService,
                outOfSampleService,
                comparisonService,
                neighborhoodService,
                stabilityService
        );
    }

    private static ParameterRobustnessAnalysisPipelineResult aggregate(
            boolean available,
            String reason,
            StageResults results
    ) {
        return aggregate(
                available,
                reason,
                results.gridSearchResult,
                results.rankingResult,
                results.outOfSampleResult,
                results.comparisonResult,
                results.neighborhoodResult,
                results.stabilityResult
        );
    }

    private static ParameterRobustnessAnalysisPipelineResult aggregate(
            boolean available,
            String reason,
            ParameterGridSearchResult gridSearchResult,
            ParameterCandidateRankingResult rankingResult,
            ParameterOutOfSampleEvaluationResult outOfSampleResult,
            ParameterPerformanceComparisonResult comparisonResult,
            ParameterNeighborhoodAnalysisResult neighborhoodResult,
            ParameterStabilityAssessmentResult stabilityResult
    ) {
        return new ParameterRobustnessAnalysisPipelineResult(
                available,
                reason,
                gridSearchResult,
                rankingResult,
                outOfSampleResult,
                comparisonResult,
                neighborhoodResult,
                stabilityResult
        );
    }

    private record Dependencies(
            SequentialParameterGridSearchService gridSearchService,
            ParameterCandidateRankingService rankingService,
            TopRankedParameterOutOfSampleEvaluationService outOfSampleService,
            TopRankedParameterPerformanceComparisonService comparisonService,
            TopRankedParameterNeighborhoodAnalysisService neighborhoodService,
            TopRankedParameterStabilityAssessmentService stabilityService
    ) {
    }

    private record StageResults(
            ParameterGridSearchResult gridSearchResult,
            ParameterCandidateRankingResult rankingResult,
            ParameterOutOfSampleEvaluationResult outOfSampleResult,
            ParameterPerformanceComparisonResult comparisonResult,
            ParameterNeighborhoodAnalysisResult neighborhoodResult,
            ParameterStabilityAssessmentResult stabilityResult
    ) {
    }

    private record PipelineRun(
            ParameterRobustnessAnalysisPipelineService service,
            Dependencies dependencies,
            StageResults results,
            List<StockData> input
    ) {
    }
}
