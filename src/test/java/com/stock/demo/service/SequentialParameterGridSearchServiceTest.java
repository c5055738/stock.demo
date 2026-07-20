package com.stock.demo.service;

import com.stock.demo.model.ParameterCandidateEvaluation;
import com.stock.demo.model.ParameterGridSearchResult;
import com.stock.demo.model.StockData;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SequentialParameterGridSearchServiceTest {

    private static final LocalDate START = LocalDate.of(2020, 1, 2);

    @Test
    void generatesExactlySevenThousandEightHundredThirtyCombinations() {
        ParameterGridSearchResult result = service(new DeterministicEvaluator()).search(prices(300));

        assertTrue(result.available());
        assertEquals(7_830, result.testedCombinations());
        assertEquals(7_830, result.candidates().size());
    }

    @Test
    void firstCandidateIsFiveTwenty() {
        ParameterCandidateEvaluation first = service(new DeterministicEvaluator())
                .search(prices(300)).candidates().get(0);

        assertEquals(5, first.shortPeriod());
        assertEquals(20, first.longPeriod());
    }

    @Test
    void lastCandidateIsFiftyTwoHundred() {
        List<ParameterCandidateEvaluation> candidates = service(new DeterministicEvaluator())
                .search(prices(300)).candidates();
        ParameterCandidateEvaluation last = candidates.get(candidates.size() - 1);

        assertEquals(50, last.shortPeriod());
        assertEquals(200, last.longPeriod());
    }

    @Test
    void everyCandidateSatisfiesShortLessThanLong() {
        List<ParameterCandidateEvaluation> candidates = service(new DeterministicEvaluator())
                .search(prices(300)).candidates();

        assertTrue(candidates.stream().allMatch(candidate -> candidate.shortPeriod() < candidate.longPeriod()));
    }

    @Test
    void everyParameterPairIsUnique() {
        List<ParameterCandidateEvaluation> candidates = service(new DeterministicEvaluator())
                .search(prices(300)).candidates();
        Set<String> pairs = new HashSet<>();
        candidates.forEach(candidate -> pairs.add(candidate.shortPeriod() + "/" + candidate.longPeriod()));

        assertEquals(candidates.size(), pairs.size());
    }

    @Test
    void candidateOrderingIsDeterministic() {
        SequentialParameterGridSearchService service = service(new DeterministicEvaluator());

        List<String> firstRun = pairs(service.search(prices(300)).candidates());
        List<String> secondRun = pairs(service.search(prices(300)).candidates());

        assertEquals(firstRun, secondRun);
    }

    @Test
    void evaluatorIsCalledExactlySevenThousandEightHundredThirtyTimes() {
        DeterministicEvaluator evaluator = new DeterministicEvaluator();

        service(evaluator).search(prices(300));

        assertEquals(7_830, evaluator.callCount);
    }

    @Test
    void noValidCandidateIsSilentlySkipped() {
        DeterministicEvaluator evaluator = new DeterministicEvaluator();

        ParameterGridSearchResult result = service(evaluator).search(prices(300));

        assertEquals(evaluator.callCount, result.testedCombinations());
        assertEquals(result.testedCombinations(), result.candidates().size());
    }

    @Test
    void insufficientInSampleDataReturnsNoCandidates() {
        DeterministicEvaluator evaluator = new DeterministicEvaluator();

        ParameterGridSearchResult result = service(evaluator).search(prices(286));

        assertFalse(result.available());
        assertEquals("INSUFFICIENT_IN_SAMPLE_MARKET_DAYS", result.unavailableReason());
        assertEquals(0, result.testedCombinations());
        assertTrue(result.candidates().isEmpty());
        assertEquals(0, evaluator.callCount);
    }

    @Test
    void emptyOutOfSampleDataReturnsNoCandidates() {
        ParameterGridSearchResult result = service(new DeterministicEvaluator()).search(List.of());

        assertFalse(result.available());
        assertEquals("NO_OUT_OF_SAMPLE_MARKET_DAYS", result.unavailableReason());
        assertEquals(0, result.testedCombinations());
        assertTrue(result.candidates().isEmpty());
    }

    @Test
    void resultCandidateListIsImmutable() {
        ParameterGridSearchResult result = service(new DeterministicEvaluator()).search(prices(300));

        assertThrows(UnsupportedOperationException.class, () -> result.candidates().add(result.candidates().get(0)));
    }

    @Test
    void changingOnlyOutOfSampleValuesDoesNotAffectCandidateResults() {
        List<StockData> original = prices(300);
        List<StockData> changedOutOfSample = new ArrayList<>(original);
        int splitIndex = (int) ((long) original.size() * 70 / 100);
        for (int index = splitIndex; index < changedOutOfSample.size(); index++) {
            StockData record = changedOutOfSample.get(index);
            changedOutOfSample.set(index, stockData(record.getDate(), 10_000 + index * 17));
        }

        ParameterGridSearchResult originalResult = service(new DeterministicEvaluator()).search(original);
        ParameterGridSearchResult changedResult = service(new DeterministicEvaluator()).search(changedOutOfSample);

        assertEquals(originalResult.candidates(), changedResult.candidates());
        assertEquals(originalResult.testedCombinations(), changedResult.testedCombinations());
    }

    @Test
    void sameInputTwiceProducesEqualCandidateOrderAndMetrics() {
        SequentialParameterGridSearchService service = service(new DeterministicEvaluator());

        ParameterGridSearchResult first = service.search(prices(300));
        ParameterGridSearchResult second = service.search(prices(300));

        assertEquals(first.candidates(), second.candidates());
    }

    @Test
    void allCandidateEvaluationRunsOnTheCallingThread() {
        DeterministicEvaluator evaluator = new DeterministicEvaluator();
        long callingThreadId = Thread.currentThread().threadId();

        service(evaluator).search(prices(300));

        assertEquals(Set.of(callingThreadId), evaluator.threadIds);
    }

    @Test
    void completeSearchCalculatesEveryRequiredMovingAverageExactlyOnce() {
        RecordingMovingAverageCalculator calculator = new RecordingMovingAverageCalculator();
        DeterministicEvaluator evaluator = new DeterministicEvaluator();
        List<StockData> selectedData = prices(300);

        service(evaluator, calculator).search(selectedData);

        assertEquals(196, calculator.periods.size());
        assertEquals(java.util.stream.IntStream.rangeClosed(5, 200).boxed().toList(), calculator.periods);
        assertTrue(calculator.calculationData.stream()
                .allMatch(data -> data == calculator.calculationData.get(0)));
        assertEquals(210, calculator.calculationData.get(0).size());
        assertEquals(selectedData.subList(0, 210), calculator.calculationData.get(0));
        assertEquals(7_830, evaluator.callCount);
        assertEquals(196, evaluator.movingAverageIdentities.size());
    }

    @Test
    void independentSearchCallsDoNotShareMovingAverageSequences() {
        RecordingMovingAverageCalculator calculator = new RecordingMovingAverageCalculator();
        DeterministicEvaluator evaluator = new DeterministicEvaluator();
        SequentialParameterGridSearchService service = service(evaluator, calculator);
        List<StockData> selectedData = prices(300);

        ParameterGridSearchResult firstResult = service.search(selectedData);
        ParameterGridSearchResult secondResult = service.search(selectedData);
        List<String> firstOrder = pairs(firstResult.candidates());
        List<String> secondOrder = pairs(secondResult.candidates());

        assertEquals(firstOrder, secondOrder);
        assertNotSame(firstResult.candidates().get(0), secondResult.candidates().get(0));
        assertEquals(392, calculator.periods.size());
        Map<Integer, Long> callsByPeriod = calculator.periods.stream()
                .collect(java.util.stream.Collectors.groupingBy(
                        period -> period,
                        LinkedHashMap::new,
                        java.util.stream.Collectors.counting()
                ));
        assertEquals(196, callsByPeriod.size());
        assertTrue(callsByPeriod.values().stream().allMatch(count -> count == 2));
        assertEquals(15_660, evaluator.callCount);
        assertEquals(392, evaluator.movingAverageIdentities.size());
    }

    private SequentialParameterGridSearchService service(ParameterCandidateEvaluator evaluator) {
        return service(evaluator, new MovingAverageCalculator());
    }

    private SequentialParameterGridSearchService service(ParameterCandidateEvaluator evaluator,
                                                         MovingAverageCalculator movingAverageCalculator) {
        return new SequentialParameterGridSearchService(
                new ParameterAnalysisDataSplitter(),
                evaluator,
                movingAverageCalculator
        );
    }

    private List<String> pairs(List<ParameterCandidateEvaluation> candidates) {
        return candidates.stream()
                .map(candidate -> candidate.shortPeriod() + "/" + candidate.longPeriod())
                .toList();
    }

    private List<StockData> prices(int count) {
        return java.util.stream.IntStream.range(0, count)
                .mapToObj(index -> stockData(START.plusDays(index), 100 + index * 0.5))
                .toList();
    }

    private StockData stockData(LocalDate date, double close) {
        return new StockData(date, close, close, close, close, 1_000);
    }

    private static class DeterministicEvaluator extends ParameterCandidateEvaluator {
        private int callCount;
        private final Set<Long> threadIds = new HashSet<>();
        private final Set<List<Double>> movingAverageIdentities =
                Collections.newSetFromMap(new IdentityHashMap<>());

        private DeterministicEvaluator() {
            super(new MovingAverageCalculator(), new TradeGenerator(), new StrategyPerformanceCalculator());
        }

        @Override
        ParameterCandidateEvaluation evaluateWithPrecomputedMovingAverages(
                List<StockData> calculationData,
                List<StockData> evaluationData,
                LocalDate evaluationStartDate,
                int shortPeriod,
                int longPeriod,
                List<Double> shortMovingAverage,
                List<Double> longMovingAverage) {
            callCount++;
            threadIds.add(Thread.currentThread().threadId());
            movingAverageIdentities.add(shortMovingAverage);
            movingAverageIdentities.add(longMovingAverage);
            double inSampleMarker = calculationData.get(0).getClose()
                    + calculationData.get(calculationData.size() - 1).getClose();
            return new ParameterCandidateEvaluation(
                    shortPeriod,
                    longPeriod,
                    0,
                    0,
                    0,
                    inSampleMarker,
                    0,
                    0
            );
        }
    }

    private static class RecordingMovingAverageCalculator extends MovingAverageCalculator {
        private final List<Integer> periods = new ArrayList<>();
        private final List<List<StockData>> calculationData = new ArrayList<>();

        @Override
        public List<Double> calculateMovingAverage(List<StockData> stockDataList, int period) {
            periods.add(period);
            calculationData.add(stockDataList);
            return super.calculateMovingAverage(stockDataList, period);
        }
    }
}
