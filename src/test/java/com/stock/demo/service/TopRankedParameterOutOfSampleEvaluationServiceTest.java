package com.stock.demo.service;

import com.stock.demo.model.FrozenParameterOutOfSampleEvaluation;
import com.stock.demo.model.ParameterCandidateEvaluation;
import com.stock.demo.model.ParameterCandidateRankingResult;
import com.stock.demo.model.ParameterOutOfSampleEvaluationResult;
import com.stock.demo.model.RankedParameterCandidate;
import com.stock.demo.model.StockData;
import com.stock.demo.model.StrategyPerformanceMetrics;
import com.stock.demo.model.Trade;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TopRankedParameterOutOfSampleEvaluationServiceTest {

    private static final LocalDate START = LocalDate.of(2020, 1, 2);

    @Test
    void rejectsNullRankingResult() {
        assertThrows(IllegalArgumentException.class, () -> recordingService().service.evaluate(prices(300), null));
    }

    @Test
    void propagatesUnavailableRankingReason() {
        ParameterOutOfSampleEvaluationResult result = recordingService().service.evaluate(
                prices(300),
                unavailableRanking("NO_ELIGIBLE_PARAMETER_COMBINATIONS")
        );

        assertFalse(result.available());
        assertEquals("NO_ELIGIBLE_PARAMETER_COMBINATIONS", result.unavailableReason());
        assertTrue(result.evaluations().isEmpty());
    }

    @Test
    void unavailableRankingDoesNotCallSplitterOrFinancialDependencies() {
        NoCallSplitter splitter = new NoCallSplitter();
        NoCallMovingAverageCalculator movingAverageCalculator = new NoCallMovingAverageCalculator();
        NoCallTradeGenerator tradeGenerator = new NoCallTradeGenerator();
        NoCallPerformanceCalculator performanceCalculator = new NoCallPerformanceCalculator();
        TopRankedParameterOutOfSampleEvaluationService service = new TopRankedParameterOutOfSampleEvaluationService(
                splitter,
                movingAverageCalculator,
                tradeGenerator,
                performanceCalculator
        );

        ParameterOutOfSampleEvaluationResult result = service.evaluate(
                prices(300),
                unavailableRanking("SOURCE_UNAVAILABLE")
        );

        assertFalse(result.available());
        assertEquals("SOURCE_UNAVAILABLE", result.unavailableReason());
    }

    @Test
    void emptyOrNullSelectedMarketDataReturnsNoOutOfSampleReason() {
        RecordingDependencies dependencies = recordingService();

        ParameterOutOfSampleEvaluationResult nullResult = dependencies.service.evaluate(null, ranking(candidate(5, 20)));
        ParameterOutOfSampleEvaluationResult emptyResult = dependencies.service.evaluate(
                List.of(),
                ranking(candidate(5, 20))
        );

        assertEquals(TopRankedParameterOutOfSampleEvaluationService.NO_OUT_OF_SAMPLE_MARKET_DAYS,
                nullResult.unavailableReason());
        assertEquals(TopRankedParameterOutOfSampleEvaluationService.NO_OUT_OF_SAMPLE_MARKET_DAYS,
                emptyResult.unavailableReason());
    }

    @Test
    void splitWithoutOutOfSampleSegmentReturnsNoOutOfSampleReason() {
        List<StockData> inSample = prices(200);
        FixedSplitter splitter = new FixedSplitter(new ParameterAnalysisDataSplitter.MarketDataSplit(
                inSample,
                inSample,
                List.of()
        ));
        RecordingDependencies dependencies = recordingService(splitter, List.of());

        ParameterOutOfSampleEvaluationResult result = dependencies.service.evaluate(
                inSample,
                ranking(candidate(5, 20))
        );

        assertFalse(result.available());
        assertEquals(TopRankedParameterOutOfSampleEvaluationService.NO_OUT_OF_SAMPLE_MARKET_DAYS,
                result.unavailableReason());
    }

    @Test
    void fewerThanTwoHundredInSampleRecordsReturnsInsufficientWarmUpReason() {
        ParameterOutOfSampleEvaluationResult result = recordingService().service.evaluate(
                prices(285),
                ranking(candidate(5, 20))
        );

        assertFalse(result.available());
        assertEquals(TopRankedParameterOutOfSampleEvaluationService.INSUFFICIENT_IN_SAMPLE_WARM_UP_MARKET_DAYS,
                result.unavailableReason());
    }

    @Test
    void exactlyTwoHundredInSampleRecordsIsSufficientWhenOutOfSampleExists() {
        ParameterOutOfSampleEvaluationResult result = recordingService().service.evaluate(
                prices(286),
                ranking(candidate(5, 20))
        );

        assertTrue(result.available());
        assertEquals(200, result.warmUpMarketDayCount());
        assertEquals(86, result.outOfSampleMarketDayCount());
    }

    @Test
    void calculationDataBeginsWithFinalTwoHundredInSampleRecords() {
        List<StockData> input = prices(300);
        RecordingDependencies dependencies = recordingService();

        dependencies.service.evaluate(input, ranking(candidate(5, 20)));

        List<StockData> calculationData = dependencies.movingAverageCalculator.dataCalls.get(0);
        assertSame(input.get(10), calculationData.get(0));
        assertSame(input.get(209), calculationData.get(199));
    }

    @Test
    void earlierInSampleRecordsAreNotPassedToMovingAverageCalculator() {
        List<StockData> input = prices(300);
        RecordingDependencies dependencies = recordingService();

        dependencies.service.evaluate(input, ranking(candidate(5, 20)));

        List<LocalDate> calculationDates = dependencies.movingAverageCalculator.dataCalls.get(0).stream()
                .map(StockData::getDate)
                .toList();
        assertTrue(input.subList(0, 10).stream()
                .map(StockData::getDate)
                .noneMatch(calculationDates::contains));
    }

    @Test
    void calculationDataContainsFinalTwoHundredInSampleRecordsFollowedByAllOutOfSampleRecords() {
        List<StockData> input = prices(300);
        RecordingDependencies dependencies = recordingService();

        dependencies.service.evaluate(input, ranking(candidate(5, 20)));

        assertEquals(input.subList(10, 300), dependencies.movingAverageCalculator.dataCalls.get(0));
    }

    @Test
    void evaluationStartDateIsFirstOutOfSampleMarketDate() {
        List<StockData> input = prices(300);
        RecordingDependencies dependencies = recordingService();

        dependencies.service.evaluate(input, ranking(candidate(5, 20)));

        assertEquals(input.get(210).getDate(), dependencies.tradeGenerator.calls.get(0).evaluationStartDate());
    }

    @Test
    void strategyPerformanceCalculatorReceivesOutOfSampleDataOnly() {
        List<StockData> input = prices(300);
        RecordingDependencies dependencies = recordingService();

        dependencies.service.evaluate(input, ranking(candidate(5, 20)));

        assertEquals(input.subList(210, 300), dependencies.performanceCalculator.dataCalls.get(0));
    }

    @Test
    void tradeGeneratorReceivesEvaluationStartDateToPreventPositionCarry() {
        List<StockData> input = prices(300);
        RecordingDependencies dependencies = recordingService();

        dependencies.service.evaluate(input, ranking(candidate(5, 20)));

        TradeCall call = dependencies.tradeGenerator.calls.get(0);
        assertEquals(input.get(210).getDate(), call.evaluationStartDate());
        assertEquals(200, call.calculationData().stream()
                .filter(record -> record.getDate().isBefore(call.evaluationStartDate()))
                .count());
    }

    @Test
    void usesExactFrozenShortAndLongPeriods() {
        RecordingDependencies dependencies = recordingService();

        dependencies.service.evaluate(
                prices(300),
                ranking(candidate(7, 31), candidate(11, 47))
        );

        assertEquals(List.of(7, 31, 11, 47), dependencies.movingAverageCalculator.periodCalls);
    }

    @Test
    void evaluatesAllFiveTopCandidatesExactlyOnce() {
        RecordingDependencies dependencies = recordingService();
        ParameterCandidateRankingResult ranking = ranking(
                candidate(5, 20),
                candidate(6, 21),
                candidate(7, 22),
                candidate(8, 23),
                candidate(9, 24)
        );

        ParameterOutOfSampleEvaluationResult result = dependencies.service.evaluate(prices(300), ranking);

        assertEquals(5, result.evaluatedCandidates());
        assertEquals(10, dependencies.movingAverageCalculator.periodCalls.size());
        assertEquals(5, dependencies.tradeGenerator.calls.size());
        assertEquals(5, dependencies.performanceCalculator.dataCalls.size());
    }

    @Test
    void candidatesAreEvaluatedInExistingRankOrder() {
        ParameterCandidateEvaluation first = candidate(12, 50);
        ParameterCandidateEvaluation second = candidate(5, 20);
        ParameterCandidateEvaluation third = candidate(10, 40);
        RecordingDependencies dependencies = recordingService();

        ParameterOutOfSampleEvaluationResult result = dependencies.service.evaluate(
                prices(300),
                ranking(first, second, third)
        );

        assertEquals(List.of(first, second, third), result.evaluations().stream()
                .map(FrozenParameterOutOfSampleEvaluation::inSampleCandidate)
                .toList());
    }

    @Test
    void outOfSamplePerformanceDoesNotChangeOriginalRankOrder() {
        List<StrategyPerformanceMetrics> responses = List.of(
                metrics(1, -100.0),
                metrics(10, 100.0)
        );
        RecordingDependencies dependencies = recordingService(new ParameterAnalysisDataSplitter(), responses);

        ParameterOutOfSampleEvaluationResult result = dependencies.service.evaluate(
                prices(300),
                ranking(candidate(5, 20), candidate(6, 21))
        );

        assertEquals(List.of(1, 2), result.evaluations().stream()
                .map(FrozenParameterOutOfSampleEvaluation::rank)
                .toList());
        assertEquals(List.of(-100.0, 100.0), result.evaluations().stream()
                .map(evaluation -> evaluation.outOfSampleCandidate().grossTotalReturn())
                .toList());
    }

    @Test
    void candidateWithZeroOutOfSampleTradesRemainsInResult() {
        RecordingDependencies dependencies = recordingService(
                new ParameterAnalysisDataSplitter(),
                List.of(metrics(0, 0.0))
        );

        ParameterOutOfSampleEvaluationResult result = dependencies.service.evaluate(
                prices(300),
                ranking(candidate(5, 20))
        );

        assertEquals(1, result.evaluatedCandidates());
        assertEquals(0, result.evaluations().get(0).outOfSampleCandidate().numberOfTrades());
    }

    @Test
    void candidateWithFewerThanSixOutOfSampleTradesRemainsInResult() {
        RecordingDependencies dependencies = recordingService(
                new ParameterAnalysisDataSplitter(),
                List.of(metrics(3, 2.0))
        );

        ParameterOutOfSampleEvaluationResult result = dependencies.service.evaluate(
                prices(300),
                ranking(candidate(5, 20))
        );

        assertEquals(3, result.evaluations().get(0).outOfSampleCandidate().numberOfTrades());
    }

    @Test
    void negativeOutOfSampleGrossReturnRemainsInResult() {
        RecordingDependencies dependencies = recordingService(
                new ParameterAnalysisDataSplitter(),
                List.of(metrics(3, -12.5))
        );

        ParameterOutOfSampleEvaluationResult result = dependencies.service.evaluate(
                prices(300),
                ranking(candidate(5, 20))
        );

        assertEquals(-12.5, result.evaluations().get(0).outOfSampleCandidate().grossTotalReturn());
    }

    @Test
    void preservesFullUnroundedOutOfSamplePrecision() {
        RecordingDependencies dependencies = recordingService(
                new ParameterAnalysisDataSplitter(),
                List.of(metrics(6, 12.344))
        );

        ParameterOutOfSampleEvaluationResult result = dependencies.service.evaluate(
                prices(300),
                ranking(candidate(5, 20))
        );

        assertEquals(12.344, result.evaluations().get(0).outOfSampleCandidate().grossTotalReturn());
    }

    @Test
    void preservesOriginalInSampleCandidateObject() {
        ParameterCandidateEvaluation original = candidate(5, 20);

        ParameterOutOfSampleEvaluationResult result = recordingService().service.evaluate(
                prices(300),
                ranking(original)
        );

        assertSame(original, result.evaluations().get(0).inSampleCandidate());
    }

    @Test
    void inSampleAndOutOfSampleCandidatesHaveIdenticalPeriods() {
        ParameterOutOfSampleEvaluationResult result = recordingService().service.evaluate(
                prices(300),
                ranking(candidate(13, 89))
        );
        FrozenParameterOutOfSampleEvaluation evaluation = result.evaluations().get(0);

        assertEquals(evaluation.inSampleCandidate().shortPeriod(),
                evaluation.outOfSampleCandidate().shortPeriod());
        assertEquals(evaluation.inSampleCandidate().longPeriod(),
                evaluation.outOfSampleCandidate().longPeriod());
    }

    @Test
    void sourceRankingListAndSelectedMarketDataAreNotModified() {
        List<StockData> selectedMarketData = new ArrayList<>(prices(300));
        List<StockData> originalMarketOrder = List.copyOf(selectedMarketData);
        ParameterCandidateRankingResult ranking = ranking(candidate(12, 50), candidate(5, 20));
        List<RankedParameterCandidate> originalRankingOrder = List.copyOf(ranking.topCandidates());

        recordingService().service.evaluate(selectedMarketData, ranking);

        assertEquals(originalMarketOrder, selectedMarketData);
        assertEquals(originalRankingOrder, ranking.topCandidates());
    }

    @Test
    void repeatedCallsWithSameDeterministicInputsProduceEqualResults() {
        RecordingDependencies dependencies = recordingService();
        ParameterCandidateRankingResult ranking = ranking(candidate(5, 20), candidate(10, 50));
        List<StockData> input = prices(300);

        ParameterOutOfSampleEvaluationResult first = dependencies.service.evaluate(input, ranking);
        ParameterOutOfSampleEvaluationResult second = dependencies.service.evaluate(input, ranking);

        assertEquals(first, second);
    }

    @Test
    void evaluationsListIsImmutable() {
        ParameterOutOfSampleEvaluationResult result = recordingService().service.evaluate(
                prices(300),
                ranking(candidate(5, 20))
        );

        assertThrows(UnsupportedOperationException.class,
                () -> result.evaluations().add(result.evaluations().get(0)));
    }

    @Test
    void frozenEvaluationRejectsNullInSampleCandidate() {
        assertThrows(IllegalArgumentException.class,
                () -> new FrozenParameterOutOfSampleEvaluation(1, null, outOfSampleCandidate(5, 20)));
    }

    @Test
    void frozenEvaluationRejectsNullOutOfSampleCandidate() {
        assertThrows(IllegalArgumentException.class,
                () -> new FrozenParameterOutOfSampleEvaluation(1, candidate(5, 20), null));
    }

    @Test
    void frozenEvaluationRejectsMismatchedParameterPeriods() {
        assertThrows(IllegalArgumentException.class, () -> new FrozenParameterOutOfSampleEvaluation(
                1,
                candidate(5, 20),
                outOfSampleCandidate(6, 20)
        ));
    }

    @Test
    void resultRejectsInconsistentEvaluatedCandidateCount() {
        FrozenParameterOutOfSampleEvaluation evaluation = evaluation(1, 5, 20);

        assertThrows(IllegalArgumentException.class, () -> new ParameterOutOfSampleEvaluationResult(
                true,
                null,
                2,
                200,
                10,
                START,
                START.plusDays(9),
                List.of(evaluation)
        ));
    }

    @Test
    void availableResultRequiresExactlyTwoHundredWarmUpRecords() {
        FrozenParameterOutOfSampleEvaluation evaluation = evaluation(1, 5, 20);

        assertThrows(IllegalArgumentException.class, () -> new ParameterOutOfSampleEvaluationResult(
                true,
                null,
                1,
                199,
                10,
                START,
                START.plusDays(9),
                List.of(evaluation)
        ));
    }

    @Test
    void availableEvaluationRanksBeginAtOneAndRemainConsecutive() {
        assertThrows(IllegalArgumentException.class, () -> new ParameterOutOfSampleEvaluationResult(
                true,
                null,
                2,
                200,
                10,
                START,
                START.plusDays(9),
                List.of(evaluation(1, 5, 20), evaluation(3, 6, 21))
        ));

        ParameterOutOfSampleEvaluationResult valid = new ParameterOutOfSampleEvaluationResult(
                true,
                null,
                2,
                200,
                10,
                START,
                START.plusDays(9),
                List.of(evaluation(1, 5, 20), evaluation(2, 6, 21))
        );
        assertEquals(List.of(1, 2), valid.evaluations().stream()
                .map(FrozenParameterOutOfSampleEvaluation::rank)
                .toList());
    }

    @Test
    void realCanonicalPipelineProducesFiniteMetricsForFrozenPair() {
        TopRankedParameterOutOfSampleEvaluationService service = new TopRankedParameterOutOfSampleEvaluationService(
                new ParameterAnalysisDataSplitter(),
                new MovingAverageCalculator(),
                new TradeGenerator(),
                new StrategyPerformanceCalculator()
        );
        ParameterCandidateEvaluation frozenCandidate = candidate(5, 20);

        ParameterOutOfSampleEvaluationResult result = service.evaluate(
                oscillatingPrices(320),
                ranking(frozenCandidate)
        );
        ParameterCandidateEvaluation outOfSample = result.evaluations().get(0).outOfSampleCandidate();

        assertTrue(result.available());
        assertSame(frozenCandidate, result.evaluations().get(0).inSampleCandidate());
        assertEquals(5, outOfSample.shortPeriod());
        assertEquals(20, outOfSample.longPeriod());
        assertTrue(Double.isFinite(outOfSample.winRate()));
        assertTrue(Double.isFinite(outOfSample.averageReturn()));
        assertTrue(Double.isFinite(outOfSample.grossTotalReturn()));
        assertTrue(Double.isFinite(outOfSample.volatility()));
        assertTrue(Double.isFinite(outOfSample.maxDrawdown()));
    }

    private RecordingDependencies recordingService() {
        return recordingService(new ParameterAnalysisDataSplitter(), List.of());
    }

    private RecordingDependencies recordingService(ParameterAnalysisDataSplitter splitter,
                                                    List<StrategyPerformanceMetrics> responses) {
        RecordingMovingAverageCalculator movingAverageCalculator = new RecordingMovingAverageCalculator();
        RecordingTradeGenerator tradeGenerator = new RecordingTradeGenerator();
        RecordingPerformanceCalculator performanceCalculator = new RecordingPerformanceCalculator(responses);
        TopRankedParameterOutOfSampleEvaluationService service = new TopRankedParameterOutOfSampleEvaluationService(
                splitter,
                movingAverageCalculator,
                tradeGenerator,
                performanceCalculator
        );
        return new RecordingDependencies(
                service,
                movingAverageCalculator,
                tradeGenerator,
                performanceCalculator
        );
    }

    private ParameterCandidateRankingResult ranking(ParameterCandidateEvaluation... candidates) {
        List<RankedParameterCandidate> rankedCandidates = new ArrayList<>();
        for (int index = 0; index < candidates.length; index++) {
            rankedCandidates.add(new RankedParameterCandidate(index + 1, candidates[index]));
        }
        return new ParameterCandidateRankingResult(
                true,
                null,
                candidates.length,
                6,
                candidates.length,
                0,
                rankedCandidates
        );
    }

    private ParameterCandidateRankingResult unavailableRanking(String reason) {
        return new ParameterCandidateRankingResult(false, reason, 0, 6, 0, 0, List.of());
    }

    private ParameterCandidateEvaluation candidate(int shortPeriod, int longPeriod) {
        return new ParameterCandidateEvaluation(shortPeriod, longPeriod, 6, 50.0, 1.0, 10.0, 8.0, -5.0);
    }

    private ParameterCandidateEvaluation outOfSampleCandidate(int shortPeriod, int longPeriod) {
        return new ParameterCandidateEvaluation(shortPeriod, longPeriod, 0, 0.0, 0.0, 0.0, 0.0, 0.0);
    }

    private FrozenParameterOutOfSampleEvaluation evaluation(int rank, int shortPeriod, int longPeriod) {
        return new FrozenParameterOutOfSampleEvaluation(
                rank,
                candidate(shortPeriod, longPeriod),
                outOfSampleCandidate(shortPeriod, longPeriod)
        );
    }

    private StrategyPerformanceMetrics metrics(int numberOfTrades, double grossTotalReturn) {
        return new StrategyPerformanceMetrics(
                numberOfTrades,
                numberOfTrades == 0 ? 0.0 : 33.333333333333336,
                numberOfTrades == 0 ? 0.0 : 1.23456789,
                grossTotalReturn,
                12.3456789,
                -9.87654321,
                List.of(),
                List.of(),
                List.of(),
                List.of()
        );
    }

    private List<StockData> prices(int count) {
        List<StockData> prices = new ArrayList<>(count);
        for (int index = 0; index < count; index++) {
            double close = 100.0 + index;
            prices.add(new StockData(
                    START.plusDays(index),
                    close,
                    close + 1,
                    close - 1,
                    close,
                    1_000
            ));
        }
        return prices;
    }

    private List<StockData> oscillatingPrices(int count) {
        List<StockData> prices = new ArrayList<>(count);
        for (int index = 0; index < count; index++) {
            double close = 100.0 + index * 0.05 + Math.sin(index / 3.0) * 8.0;
            prices.add(new StockData(
                    START.plusDays(index),
                    close,
                    close + 1,
                    close - 1,
                    close,
                    1_000
            ));
        }
        return prices;
    }

    private record RecordingDependencies(
            TopRankedParameterOutOfSampleEvaluationService service,
            RecordingMovingAverageCalculator movingAverageCalculator,
            RecordingTradeGenerator tradeGenerator,
            RecordingPerformanceCalculator performanceCalculator
    ) {
    }

    private record TradeCall(List<StockData> calculationData, LocalDate evaluationStartDate) {
    }

    private static class RecordingMovingAverageCalculator extends MovingAverageCalculator {
        private final List<List<StockData>> dataCalls = new ArrayList<>();
        private final List<Integer> periodCalls = new ArrayList<>();

        @Override
        public List<Double> calculateMovingAverage(List<StockData> stockDataList, int period) {
            dataCalls.add(List.copyOf(stockDataList));
            periodCalls.add(period);
            return stockDataList.stream().map(ignored -> 1.0).toList();
        }
    }

    private static class RecordingTradeGenerator extends TradeGenerator {
        private final List<TradeCall> calls = new ArrayList<>();

        @Override
        public List<Trade> generate(List<StockData> stockData,
                                    List<Double> shortMovingAverage,
                                    List<Double> longMovingAverage,
                                    LocalDate firstEvaluationDate) {
            calls.add(new TradeCall(List.copyOf(stockData), firstEvaluationDate));
            return List.of();
        }
    }

    private static class RecordingPerformanceCalculator extends StrategyPerformanceCalculator {
        private final List<StrategyPerformanceMetrics> responses;
        private final List<List<StockData>> dataCalls = new ArrayList<>();

        private RecordingPerformanceCalculator(List<StrategyPerformanceMetrics> responses) {
            this.responses = List.copyOf(responses);
        }

        @Override
        StrategyPerformanceMetrics calculateUnroundedMetrics(List<StockData> stockDataList,
                                                              List<Trade> completedTrades) {
            dataCalls.add(List.copyOf(stockDataList));
            if (responses.isEmpty()) {
                return new StrategyPerformanceMetrics(
                        0, 0, 0, 0, 0, 0,
                        List.of(), List.of(), List.of(), List.of()
                );
            }
            return responses.get(Math.min(dataCalls.size() - 1, responses.size() - 1));
        }
    }

    private static class FixedSplitter extends ParameterAnalysisDataSplitter {
        private final MarketDataSplit split;

        private FixedSplitter(MarketDataSplit split) {
            this.split = split;
        }

        @Override
        public MarketDataSplit split(List<StockData> selectedMarketData) {
            return split;
        }
    }

    private static class NoCallSplitter extends ParameterAnalysisDataSplitter {
        @Override
        public MarketDataSplit split(List<StockData> selectedMarketData) {
            throw new AssertionError("Splitter must not be called.");
        }
    }

    private static class NoCallMovingAverageCalculator extends MovingAverageCalculator {
        @Override
        public List<Double> calculateMovingAverage(List<StockData> stockDataList, int period) {
            throw new AssertionError("Moving-average calculator must not be called.");
        }
    }

    private static class NoCallTradeGenerator extends TradeGenerator {
        @Override
        public List<Trade> generate(List<StockData> stockData,
                                    List<Double> shortMovingAverage,
                                    List<Double> longMovingAverage,
                                    LocalDate firstEvaluationDate) {
            throw new AssertionError("Trade generator must not be called.");
        }
    }

    private static class NoCallPerformanceCalculator extends StrategyPerformanceCalculator {
        @Override
        StrategyPerformanceMetrics calculateUnroundedMetrics(List<StockData> stockDataList,
                                                              List<Trade> completedTrades) {
            throw new AssertionError("Performance calculator must not be called.");
        }
    }
}
