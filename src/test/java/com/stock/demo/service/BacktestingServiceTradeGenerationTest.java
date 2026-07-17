package com.stock.demo.service;

import com.stock.demo.model.BacktestResult;
import com.stock.demo.model.StockData;
import com.stock.demo.model.Trade;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BacktestingServiceTradeGenerationTest {

    private static final LocalDate START = LocalDate.of(2024, 1, 2);
    private final TradeGenerator tradeGenerator = new TradeGenerator();

    @Test
    void completedBuySellSignalKeepsExistingSameDayCloseExecution() {
        List<StockData> prices = prices(100, 101, 102, 99);
        List<Double> shortAverage = List.of(0.0, 1.0, 2.0, 0.0);
        List<Double> longAverage = List.of(0.0, 2.0, 1.0, 2.0);

        List<Trade> trades = tradeGenerator.generate(prices, shortAverage, longAverage);

        assertEquals(1, trades.size());
        assertEquals(START.plusDays(2), trades.get(0).getBuyDate());
        assertEquals(START.plusDays(3), trades.get(0).getSellDate());
        assertEquals(102, trades.get(0).getBuyPrice());
        assertEquals(99, trades.get(0).getSellPrice());
    }

    @Test
    void openPositionAtEndOfTestPeriodIsExcluded() {
        List<StockData> prices = prices(100, 101, 102, 103);
        List<Double> shortAverage = List.of(0.0, 1.0, 2.0, 3.0);
        List<Double> longAverage = List.of(0.0, 2.0, 1.0, 2.0);

        List<Trade> trades = tradeGenerator.generate(prices, shortAverage, longAverage);

        assertTrue(trades.isEmpty());
        BacktestChartDataBuilder chartDataBuilder = new BacktestChartDataBuilder();
        assertTrue(chartDataBuilder.build(prices, shortAverage, longAverage, trades).tradeSignals().isEmpty());
    }

    @Test
    void crossoverBeforeEvaluationBoundaryDoesNotCreateSyntheticBuy() {
        List<StockData> prices = prices(100, 101, 102, 103, 104);
        List<Double> shortAverage = List.of(0.0, 2.0, 3.0, 3.0, 3.0);
        List<Double> longAverage = List.of(1.0, 1.0, 2.0, 2.0, 2.0);

        List<Trade> trades = tradeGenerator.generate(
                prices,
                shortAverage,
                longAverage,
                START.plusDays(2)
        );

        assertTrue(trades.isEmpty());
    }

    @Test
    void crossoverInsideEvaluationBoundaryCreatesOnlyBoundaryContainedTrade() {
        List<StockData> prices = prices(100, 101, 102, 105, 99);
        List<Double> shortAverage = List.of(0.0, 0.0, 0.0, 2.0, 0.0);
        List<Double> longAverage = List.of(1.0, 1.0, 1.0, 1.0, 1.0);

        List<Trade> trades = tradeGenerator.generate(
                prices,
                shortAverage,
                longAverage,
                START.plusDays(2)
        );

        assertEquals(1, trades.size());
        assertEquals(START.plusDays(3), trades.get(0).getBuyDate());
        assertEquals(START.plusDays(4), trades.get(0).getSellDate());
    }

    @Test
    void insufficientDateRangeValidationRemainsUnchanged() {
        List<StockData> prices = prices(100, 101, 102, 103);
        CsvLoader csvLoader = new CsvLoader() {
            @Override
            public List<StockData> loadStockData(String filename) {
                return prices;
            }
        };
        MovingAverageCalculator movingAverageCalculator = new MovingAverageCalculator();
        StrategyPerformanceCalculator performanceCalculator = new StrategyPerformanceCalculator();
        OutOfSampleComparisonCalculator comparisonCalculator = new OutOfSampleComparisonCalculator();
        OutOfSampleAnalysisService analysisService = new OutOfSampleAnalysisService(
                movingAverageCalculator,
                tradeGenerator,
                performanceCalculator,
                comparisonCalculator
        );
        BacktestingService backtestingService = new BacktestingService(
                csvLoader,
                movingAverageCalculator,
                new RiskAnalysisService(),
                new ExplanationService(),
                performanceCalculator,
                new BacktestChartDataBuilder(),
                tradeGenerator,
                analysisService,
                new CostAnalysisService(performanceCalculator),
                new BenchmarkComparisonService(performanceCalculator)
        );

        RuntimeException exception = assertThrows(
                RuntimeException.class,
                () -> backtestingService.runBacktest("TEST", 2, 5)
        );

        assertEquals(
                "The selected date range is too short for the selected long moving average period.",
                exception.getMessage()
        );
    }

    @Test
    void unavailableAnalysisDoesNotBreakAValidFullRangeBacktest() {
        List<StockData> prices = prices(100, 101, 102, 103, 104, 105);
        CsvLoader csvLoader = new CsvLoader() {
            @Override
            public List<StockData> loadStockData(String filename) {
                return prices;
            }
        };
        MovingAverageCalculator movingAverageCalculator = new MovingAverageCalculator();
        StrategyPerformanceCalculator performanceCalculator = new StrategyPerformanceCalculator();
        OutOfSampleAnalysisService analysisService = new OutOfSampleAnalysisService(
                movingAverageCalculator,
                tradeGenerator,
                performanceCalculator,
                new OutOfSampleComparisonCalculator()
        );
        BacktestingService backtestingService = new BacktestingService(
                csvLoader,
                movingAverageCalculator,
                new RiskAnalysisService(),
                new ExplanationService(),
                performanceCalculator,
                new BacktestChartDataBuilder(),
                tradeGenerator,
                analysisService,
                new CostAnalysisService(performanceCalculator),
                new BenchmarkComparisonService(performanceCalculator)
        );

        BacktestResult result = backtestingService.runBacktest("TEST", 2, 5);

        assertEquals(6, result.getMarketPriceSeries().size());
        assertFalse(result.getOutOfSampleAnalysis().available());
        assertEquals(
                "INSUFFICIENT_IN_SAMPLE_MARKET_DAYS",
                result.getOutOfSampleAnalysis().unavailableReason()
        );
        assertEquals(0, result.getCostAnalysis().commissionBpsPerSide());
        assertEquals(0, result.getCostAnalysis().slippageBpsPerSide());
        assertEquals(result.getGrossTotalReturn(), result.getCostAnalysis().netTotalReturn());
    }

    private List<StockData> prices(double... closes) {
        return java.util.stream.IntStream.range(0, closes.length)
                .mapToObj(index -> new StockData(
                        START.plusDays(index), closes[index], closes[index], closes[index], closes[index], 1_000))
                .toList();
    }
}
