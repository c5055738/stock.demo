package com.stock.demo.service;

import com.stock.demo.model.StockData;
import com.stock.demo.model.Trade;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BacktestingServiceTradeGenerationTest {

    private static final LocalDate START = LocalDate.of(2024, 1, 2);
    private final BacktestingService service = new BacktestingService(null, null, null, null, null, null);

    @Test
    void completedBuySellSignalKeepsExistingSameDayCloseExecution() {
        List<StockData> prices = prices(100, 101, 102, 99);
        List<Double> shortAverage = List.of(0.0, 1.0, 2.0, 0.0);
        List<Double> longAverage = List.of(0.0, 2.0, 1.0, 2.0);

        List<Trade> trades = service.generateTrades(prices, shortAverage, longAverage);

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

        List<Trade> trades = service.generateTrades(prices, shortAverage, longAverage);

        assertTrue(trades.isEmpty());
        BacktestChartDataBuilder chartDataBuilder = new BacktestChartDataBuilder();
        assertTrue(chartDataBuilder.build(prices, shortAverage, longAverage, trades).tradeSignals().isEmpty());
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
        BacktestingService backtestingService = new BacktestingService(
                csvLoader,
                new MovingAverageCalculator(),
                new RiskAnalysisService(),
                new ExplanationService(),
                new StrategyPerformanceCalculator(),
                new BacktestChartDataBuilder()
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

    private List<StockData> prices(double... closes) {
        return java.util.stream.IntStream.range(0, closes.length)
                .mapToObj(index -> new StockData(
                        START.plusDays(index), closes[index], closes[index], closes[index], closes[index], 1_000))
                .toList();
    }
}
