package com.stock.demo.service;

import com.stock.demo.model.ParameterCandidateEvaluation;
import com.stock.demo.model.StockData;
import com.stock.demo.model.StrategyPerformanceMetrics;
import com.stock.demo.model.Trade;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ParameterCandidateEvaluatorTest {

    private static final LocalDate START = LocalDate.of(2020, 1, 2);

    @Test
    void validCandidateReturnsFiniteCanonicalScalarValues() {
        ParameterCandidateEvaluation candidate = evaluator().evaluate(
                prices(230),
                prices(230).subList(200, 230),
                START.plusDays(200),
                5,
                20
        );

        assertEquals(5, candidate.shortPeriod());
        assertEquals(20, candidate.longPeriod());
        assertTrue(Double.isFinite(candidate.winRate()));
        assertTrue(Double.isFinite(candidate.averageReturn()));
        assertTrue(Double.isFinite(candidate.grossTotalReturn()));
        assertTrue(Double.isFinite(candidate.volatility()));
        assertTrue(Double.isFinite(candidate.maxDrawdown()));
    }

    @Test
    void candidateMatchesDirectCanonicalPipeline() {
        List<StockData> calculationData = oscillatingPrices(240);
        List<StockData> evaluationData = List.copyOf(calculationData.subList(200, calculationData.size()));
        LocalDate evaluationStartDate = calculationData.get(200).getDate();
        MovingAverageCalculator movingAverageCalculator = new MovingAverageCalculator();
        TradeGenerator tradeGenerator = new TradeGenerator();
        StrategyPerformanceCalculator performanceCalculator = new StrategyPerformanceCalculator();

        List<Double> shortAverage = movingAverageCalculator.calculateMovingAverage(calculationData, 5);
        List<Double> longAverage = movingAverageCalculator.calculateMovingAverage(calculationData, 20);
        List<Trade> trades = tradeGenerator.generate(
                calculationData,
                shortAverage,
                longAverage,
                evaluationStartDate
        );
        StrategyPerformanceMetrics expected = performanceCalculator.calculateUnroundedMetrics(evaluationData, trades);
        ParameterCandidateEvaluation actual = new ParameterCandidateEvaluator(
                movingAverageCalculator,
                tradeGenerator,
                performanceCalculator
        ).evaluate(calculationData, evaluationData, evaluationStartDate, 5, 20);

        assertEquals(expected.getNumberOfTrades(), actual.numberOfTrades());
        assertEquals(expected.getWinRate(), actual.winRate());
        assertEquals(expected.getAverageReturn(), actual.averageReturn());
        assertEquals(expected.getGrossTotalReturn(), actual.grossTotalReturn());
        assertEquals(expected.getVolatility(), actual.volatility());
        assertEquals(expected.getMaxDrawdown(), actual.maxDrawdown());
    }

    @Test
    void candidateUsesUnroundedMetricsRatherThanPublicDisplayValues() {
        List<StockData> calculationData = oscillatingPrices(260);
        List<StockData> evaluationData = List.copyOf(calculationData.subList(200, calculationData.size()));
        LocalDate evaluationStartDate = calculationData.get(200).getDate();
        MovingAverageCalculator movingAverageCalculator = new MovingAverageCalculator();
        TradeGenerator tradeGenerator = new TradeGenerator();
        StrategyPerformanceCalculator performanceCalculator = new StrategyPerformanceCalculator();
        List<Double> shortAverage = movingAverageCalculator.calculateMovingAverage(calculationData, 5);
        List<Double> longAverage = movingAverageCalculator.calculateMovingAverage(calculationData, 20);
        List<Trade> trades = tradeGenerator.generate(
                calculationData,
                shortAverage,
                longAverage,
                evaluationStartDate
        );
        StrategyPerformanceMetrics unrounded = performanceCalculator.calculateUnroundedMetrics(
                evaluationData,
                trades
        );
        StrategyPerformanceMetrics rounded = performanceCalculator.calculate(evaluationData, trades);

        ParameterCandidateEvaluation candidate = new ParameterCandidateEvaluator(
                movingAverageCalculator,
                tradeGenerator,
                performanceCalculator
        ).evaluate(calculationData, evaluationData, evaluationStartDate, 5, 20);

        assertEquals(unrounded.getGrossTotalReturn(), candidate.grossTotalReturn());
        assertEquals(unrounded.getVolatility(), candidate.volatility());
        assertEquals(unrounded.getMaxDrawdown(), candidate.maxDrawdown());
        assertNotEquals(rounded.getGrossTotalReturn(), candidate.grossTotalReturn());
    }

    @Test
    void warmUpTradesAreExcludedFromGeneratedCompletedTrades() {
        RecordingTradeGenerator tradeGenerator = new RecordingTradeGenerator();
        List<StockData> calculationData = oscillatingPrices(230);
        List<StockData> evaluationData = List.copyOf(calculationData.subList(200, calculationData.size()));
        LocalDate evaluationStartDate = calculationData.get(200).getDate();

        new ParameterCandidateEvaluator(
                new MovingAverageCalculator(),
                tradeGenerator,
                new StrategyPerformanceCalculator()
        ).evaluate(calculationData, evaluationData, evaluationStartDate, 5, 20);

        assertTrue(tradeGenerator.generatedTrades.stream()
                .allMatch(trade -> !trade.getBuyDate().isBefore(evaluationStartDate)
                        && !trade.getSellDate().isBefore(evaluationStartDate)));
    }

    @Test
    void evaluationUsesTheCommonIndexTwoHundredStartDate() {
        RecordingTradeGenerator tradeGenerator = new RecordingTradeGenerator();
        List<StockData> calculationData = prices(230);
        List<StockData> evaluationData = List.copyOf(calculationData.subList(200, calculationData.size()));
        LocalDate expectedStart = calculationData.get(200).getDate();

        new ParameterCandidateEvaluator(
                new MovingAverageCalculator(),
                tradeGenerator,
                new StrategyPerformanceCalculator()
        ).evaluate(calculationData, evaluationData, expectedStart, 5, 20);

        assertEquals(expectedStart, tradeGenerator.firstEvaluationDate);
        assertEquals(expectedStart, evaluationData.get(0).getDate());
    }

    @Test
    void zeroTradeCandidateReturnsSafeZeroTradeScalars() {
        List<StockData> calculationData = flatPrices(230);
        List<StockData> evaluationData = List.copyOf(calculationData.subList(200, calculationData.size()));

        ParameterCandidateEvaluation candidate = evaluator().evaluate(
                calculationData,
                evaluationData,
                calculationData.get(200).getDate(),
                5,
                20
        );

        assertEquals(0, candidate.numberOfTrades());
        assertEquals(0, candidate.winRate());
        assertEquals(0, candidate.averageReturn());
        assertEquals(0, candidate.grossTotalReturn());
    }

    @Test
    void rejectsShortPeriodThatIsNotLessThanLongPeriod() {
        List<StockData> data = prices(230);

        assertThrows(IllegalArgumentException.class, () -> evaluator().evaluate(
                data,
                data.subList(200, data.size()),
                data.get(200).getDate(),
                20,
                20
        ));
    }

    @Test
    void rejectsPeriodsOutsideTheFixedSearchRange() {
        List<StockData> data = prices(230);

        assertThrows(IllegalArgumentException.class, () -> evaluator().evaluate(
                data, data.subList(200, data.size()), data.get(200).getDate(), 4, 20
        ));
        assertThrows(IllegalArgumentException.class, () -> evaluator().evaluate(
                data, data.subList(200, data.size()), data.get(200).getDate(), 5, 201
        ));
    }

    @Test
    void rejectsNonFiniteCanonicalMetrics() {
        List<StockData> calculationData = prices(230);
        List<StockData> evaluationData = List.copyOf(calculationData.subList(200, calculationData.size()));
        StrategyPerformanceCalculator nonFiniteCalculator = new StrategyPerformanceCalculator() {
            @Override
            StrategyPerformanceMetrics calculateUnroundedMetrics(List<StockData> stockDataList,
                                                                  List<Trade> completedTrades) {
                return new StrategyPerformanceMetrics(
                        0, Double.NaN, 0, 0, 0, 0,
                        List.of(), List.of(), List.of(), List.of()
                );
            }
        };

        assertThrows(IllegalArgumentException.class, () -> new ParameterCandidateEvaluator(
                new MovingAverageCalculator(),
                new TradeGenerator(),
                nonFiniteCalculator
        ).evaluate(calculationData, evaluationData, calculationData.get(200).getDate(), 5, 20));
    }

    @Test
    void inputListsAreNotModified() {
        ArrayList<StockData> calculationData = new ArrayList<>(oscillatingPrices(230));
        ArrayList<StockData> evaluationData = new ArrayList<>(calculationData.subList(200, calculationData.size()));
        List<StockData> calculationSnapshot = List.copyOf(calculationData);
        List<StockData> evaluationSnapshot = List.copyOf(evaluationData);

        evaluator().evaluate(
                calculationData,
                evaluationData,
                calculationData.get(200).getDate(),
                5,
                20
        );

        assertEquals(calculationSnapshot, calculationData);
        assertEquals(evaluationSnapshot, evaluationData);
    }

    @Test
    void candidateRecordContainsOnlyPeriodsAndScalarMetrics() {
        String[] componentNames = Arrays.stream(ParameterCandidateEvaluation.class.getRecordComponents())
                .map(component -> component.getName())
                .toArray(String[]::new);

        assertArrayEquals(new String[]{
                "shortPeriod",
                "longPeriod",
                "numberOfTrades",
                "winRate",
                "averageReturn",
                "grossTotalReturn",
                "volatility",
                "maxDrawdown"
        }, componentNames);
    }

    @Test
    void precomputedPathMatchesReferencePathAndAcceptsWarmUpNulls() {
        List<StockData> calculationData = oscillatingPrices(260);
        List<StockData> evaluationData = List.copyOf(calculationData.subList(200, calculationData.size()));
        LocalDate evaluationStartDate = calculationData.get(200).getDate();
        MovingAverageCalculator calculator = new MovingAverageCalculator();
        ParameterCandidateEvaluator evaluator = evaluator();
        List<Double> shortMovingAverage = Collections.unmodifiableList(
                calculator.calculateMovingAverage(calculationData, 5)
        );
        List<Double> longMovingAverage = Collections.unmodifiableList(
                calculator.calculateMovingAverage(calculationData, 20)
        );
        List<Double> shortSnapshot = new ArrayList<>(shortMovingAverage);
        List<Double> longSnapshot = new ArrayList<>(longMovingAverage);

        ParameterCandidateEvaluation reference = evaluator.evaluate(
                calculationData, evaluationData, evaluationStartDate, 5, 20
        );
        ParameterCandidateEvaluation precomputed = evaluator.evaluateWithPrecomputedMovingAverages(
                calculationData,
                evaluationData,
                evaluationStartDate,
                5,
                20,
                shortMovingAverage,
                longMovingAverage
        );

        assertEquals(reference, precomputed);
        assertTrue(shortMovingAverage.subList(0, 4).stream().allMatch(value -> value == null));
        assertTrue(longMovingAverage.subList(0, 19).stream().allMatch(value -> value == null));
        assertEquals(shortSnapshot, shortMovingAverage);
        assertEquals(longSnapshot, longMovingAverage);
    }

    @Test
    void precomputedPathRejectsInvalidMovingAverageInputs() {
        List<StockData> calculationData = prices(230);
        List<StockData> evaluationData = List.copyOf(calculationData.subList(200, calculationData.size()));
        LocalDate evaluationStartDate = calculationData.get(200).getDate();
        MovingAverageCalculator calculator = new MovingAverageCalculator();
        List<Double> shortMovingAverage = calculator.calculateMovingAverage(calculationData, 5);
        List<Double> longMovingAverage = calculator.calculateMovingAverage(calculationData, 20);
        ParameterCandidateEvaluator evaluator = evaluator();

        assertThrows(IllegalArgumentException.class, () -> evaluator.evaluateWithPrecomputedMovingAverages(
                calculationData, evaluationData, evaluationStartDate, 5, 20, null, longMovingAverage
        ));
        assertThrows(IllegalArgumentException.class, () -> evaluator.evaluateWithPrecomputedMovingAverages(
                calculationData, evaluationData, evaluationStartDate, 5, 20, shortMovingAverage, null
        ));
        assertThrows(IllegalArgumentException.class, () -> evaluator.evaluateWithPrecomputedMovingAverages(
                calculationData,
                evaluationData,
                evaluationStartDate,
                5,
                20,
                shortMovingAverage.subList(0, shortMovingAverage.size() - 1),
                longMovingAverage
        ));
        assertThrows(IllegalArgumentException.class, () -> evaluator.evaluateWithPrecomputedMovingAverages(
                calculationData,
                evaluationData,
                evaluationStartDate,
                5,
                20,
                shortMovingAverage,
                longMovingAverage.subList(0, longMovingAverage.size() - 1)
        ));
        assertThrows(IllegalArgumentException.class, () -> evaluator.evaluateWithPrecomputedMovingAverages(
                calculationData,
                evaluationData,
                evaluationStartDate,
                20,
                20,
                longMovingAverage,
                longMovingAverage
        ));
    }

    private ParameterCandidateEvaluator evaluator() {
        return new ParameterCandidateEvaluator(
                new MovingAverageCalculator(),
                new TradeGenerator(),
                new StrategyPerformanceCalculator()
        );
    }

    private List<StockData> prices(int count) {
        return java.util.stream.IntStream.range(0, count)
                .mapToObj(index -> stockData(START.plusDays(index), 100 + index * 0.2))
                .toList();
    }

    private List<StockData> flatPrices(int count) {
        return java.util.stream.IntStream.range(0, count)
                .mapToObj(index -> stockData(START.plusDays(index), 100))
                .toList();
    }

    private List<StockData> oscillatingPrices(int count) {
        return java.util.stream.IntStream.range(0, count)
                .mapToObj(index -> stockData(
                        START.plusDays(index),
                        100 + Math.sin(index / 4.0) * 12 + index * 0.03
                ))
                .toList();
    }

    private StockData stockData(LocalDate date, double close) {
        return new StockData(date, close, close, close, close, 1_000);
    }

    private static class RecordingTradeGenerator extends TradeGenerator {
        private LocalDate firstEvaluationDate;
        private List<Trade> generatedTrades = List.of();

        @Override
        public List<Trade> generate(List<StockData> stockData,
                                    List<Double> shortMovingAverage,
                                    List<Double> longMovingAverage,
                                    LocalDate firstEvaluationDate) {
            this.firstEvaluationDate = firstEvaluationDate;
            generatedTrades = super.generate(
                    stockData,
                    shortMovingAverage,
                    longMovingAverage,
                    firstEvaluationDate
            );
            return generatedTrades;
        }
    }
}
