package com.stock.demo.service;

import com.stock.demo.model.BenchmarkComparison;
import com.stock.demo.model.BenchmarkComparisonOutcome;
import com.stock.demo.model.CostAnalysis;
import com.stock.demo.model.MetricTimeSeriesPoint;
import com.stock.demo.model.StockData;
import com.stock.demo.model.StrategyPerformanceMetrics;
import com.stock.demo.model.TransactionCostSettings;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BenchmarkComparisonServiceTest {

    private static final LocalDate START = LocalDate.of(2024, 1, 2);
    private final StrategyPerformanceCalculator performanceCalculator = new StrategyPerformanceCalculator();
    private final BenchmarkComparisonService service = new BenchmarkComparisonService(performanceCalculator);

    @Test
    void benchmarkUsesFirstAndLastSelectedCloseAndOnlyOneRoundTripCost() {
        List<StockData> prices = prices(100, 105, 110);
        TransactionCostSettings settings = new TransactionCostSettings(10, 5);
        double expectedNet = ((110 * (1 - 0.0015)) / (100 * (1 + 0.0015)) - 1) * 100;

        BenchmarkComparison result = service.calculate(
                prices,
                metrics(5),
                costAnalysis(4),
                settings
        );

        assertEquals(START, result.startDate());
        assertEquals(START.plusDays(2), result.endDate());
        assertEquals(3, result.marketDayCount());
        assertEquals(100, result.entryPrice());
        assertEquals(110, result.exitPrice());
        assertEquals(10, result.benchmarkGrossTotalReturn());
        assertEquals(round(expectedNet), result.benchmarkNetTotalReturn());
    }

    @Test
    void volatilityAndDrawdownReuseCanonicalSampleConventions() {
        List<StockData> prices = prices(100, 110, 90);
        List<Double> dailyReturns = List.of(0.10, 90.0 / 110.0 - 1);
        double expectedVolatility = performanceCalculator.calculateAnnualisedSampleVolatility(dailyReturns);

        BenchmarkComparison result = service.calculate(
                prices,
                metrics(0),
                costAnalysis(0),
                TransactionCostSettings.ZERO
        );

        assertEquals(round(expectedVolatility), result.benchmarkVolatility());
        assertEquals(-18.18, result.benchmarkMaxDrawdown());
        assertFinite(result);
    }

    @Test
    void grossAndNetExcessReturnsUseCorrespondingRoundedValues() {
        List<StockData> prices = prices(100, 110);

        BenchmarkComparison result = service.calculate(
                prices,
                metrics(15),
                costAnalysis(13),
                TransactionCostSettings.ZERO
        );

        assertEquals(5, result.grossExcessReturnPercentagePoints());
        assertEquals(3, result.netExcessReturnPercentagePoints());
        assertEquals(BenchmarkComparisonOutcome.OUTPERFORMED, result.grossComparisonOutcome());
        assertEquals(BenchmarkComparisonOutcome.OUTPERFORMED, result.netComparisonOutcome());
    }

    @Test
    void underperformedOutcomeUsesNegativeRoundedExcessReturn() {
        BenchmarkComparison result = service.calculate(
                prices(100, 110),
                metrics(5),
                costAnalysis(4),
                TransactionCostSettings.ZERO
        );

        assertEquals(-5, result.grossExcessReturnPercentagePoints());
        assertEquals(BenchmarkComparisonOutcome.UNDERPERFORMED, result.grossComparisonOutcome());
        assertEquals(BenchmarkComparisonOutcome.UNDERPERFORMED, result.netComparisonOutcome());
    }

    @Test
    void equalOutcomeIsBasedOnTwoDecimalRoundedExcessReturn() {
        BenchmarkComparison result = service.calculate(
                prices(100, 100.004),
                metrics(0),
                costAnalysis(0),
                TransactionCostSettings.ZERO
        );

        assertEquals(0, result.grossExcessReturnPercentagePoints());
        assertEquals(0, result.netExcessReturnPercentagePoints());
        assertEquals(BenchmarkComparisonOutcome.EQUAL, result.grossComparisonOutcome());
        assertEquals(BenchmarkComparisonOutcome.EQUAL, result.netComparisonOutcome());
    }

    @Test
    void benchmarkUsesOnlyRecordsPassedFromTheSelectedRange() {
        List<StockData> allPrices = prices(50, 100, 120, 80);
        List<StockData> selectedPrices = allPrices.subList(1, 3);

        BenchmarkComparison result = service.calculate(
                selectedPrices,
                metrics(0),
                costAnalysis(0),
                TransactionCostSettings.ZERO
        );

        assertEquals(START.plusDays(1), result.startDate());
        assertEquals(START.plusDays(2), result.endDate());
        assertEquals(100, result.entryPrice());
        assertEquals(120, result.exitPrice());
        assertEquals(2, result.marketDayCount());
    }

    private StrategyPerformanceMetrics metrics(double grossTotalReturn) {
        return new StrategyPerformanceMetrics(
                0,
                0,
                0,
                grossTotalReturn,
                0,
                0,
                List.<MetricTimeSeriesPoint>of(),
                List.of(),
                List.of(),
                List.of()
        );
    }

    private CostAnalysis costAnalysis(double netTotalReturn) {
        return new CostAnalysis(0, 0, 0, 0, 0, 0, 0, netTotalReturn, 0, 0, 0, 0, 0);
    }

    private List<StockData> prices(double... closes) {
        return java.util.stream.IntStream.range(0, closes.length)
                .mapToObj(index -> new StockData(
                        START.plusDays(index),
                        closes[index],
                        closes[index],
                        closes[index],
                        closes[index],
                        1_000
                ))
                .toList();
    }

    private double round(double value) {
        return Math.round(value * 100.0) / 100.0;
    }

    private void assertFinite(BenchmarkComparison result) {
        assertTrue(Double.isFinite(result.entryPrice()));
        assertTrue(Double.isFinite(result.exitPrice()));
        assertTrue(Double.isFinite(result.benchmarkGrossTotalReturn()));
        assertTrue(Double.isFinite(result.benchmarkNetTotalReturn()));
        assertTrue(Double.isFinite(result.benchmarkVolatility()));
        assertTrue(Double.isFinite(result.benchmarkMaxDrawdown()));
        assertTrue(Double.isFinite(result.strategyGrossTotalReturn()));
        assertTrue(Double.isFinite(result.strategyNetTotalReturn()));
        assertTrue(Double.isFinite(result.grossExcessReturnPercentagePoints()));
        assertTrue(Double.isFinite(result.netExcessReturnPercentagePoints()));
    }
}
