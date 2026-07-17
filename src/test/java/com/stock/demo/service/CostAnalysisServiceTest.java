package com.stock.demo.service;

import com.stock.demo.model.CostAnalysis;
import com.stock.demo.model.StockData;
import com.stock.demo.model.StrategyPerformanceMetrics;
import com.stock.demo.model.Trade;
import com.stock.demo.model.TransactionCostSettings;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CostAnalysisServiceTest {

    private static final LocalDate START = LocalDate.of(2024, 1, 2);
    private final StrategyPerformanceCalculator grossCalculator = new StrategyPerformanceCalculator();
    private final CostAnalysisService service = new CostAnalysisService(grossCalculator);

    @Test
    void zeroCostsKeepNetTradeAndTotalReturnsEqualToGross() {
        List<Trade> trades = List.of(trade(0, 1, 100, 110));
        StrategyPerformanceMetrics grossMetrics = grossCalculator.calculate(List.of(), trades);

        CostAnalysis result = service.calculate(trades, grossMetrics, TransactionCostSettings.ZERO);

        assertEquals(0.10, service.netTradeReturn(trades.get(0), 0), 1e-12);
        assertEquals(grossMetrics.getGrossTotalReturn(), result.netTotalReturn());
        assertEquals(grossMetrics.getAverageReturn(), result.netAverageTradeReturn());
        assertEquals(grossMetrics.getWinRate(), result.netWinRate());
        assertEquals(0, result.returnReductionPercentagePoints());
    }

    @Test
    void knownTradeUsesEffectiveBuyAndSellPriceFormula() {
        Trade trade = trade(0, 1, 100, 110);
        TransactionCostSettings settings = new TransactionCostSettings(10, 5);
        double expected = (110 * (1 - 0.0015)) / (100 * (1 + 0.0015)) - 1;

        double actual = service.netTradeReturn(trade, settings.costRatePerSide());

        assertEquals(expected, actual, 1e-12);
    }

    @Test
    void multipleNetReturnsCompoundAndAverageArithmetically() {
        List<Trade> trades = List.of(
                trade(0, 1, 100, 120),
                trade(2, 3, 100, 90)
        );
        TransactionCostSettings settings = new TransactionCostSettings(20, 5);
        StrategyPerformanceMetrics grossMetrics = grossCalculator.calculate(List.of(), trades);
        double first = service.netTradeReturn(trades.get(0), settings.costRatePerSide());
        double second = service.netTradeReturn(trades.get(1), settings.costRatePerSide());

        CostAnalysis result = service.calculate(trades, grossMetrics, settings);

        assertEquals(round(((1 + first) * (1 + second) - 1) * 100), result.netTotalReturn());
        assertEquals(round((first + second) / 2 * 100), result.netAverageTradeReturn());
        assertEquals(50, result.netWinRate());
    }

    @Test
    void countsSidesAndReturnReductionMatchCompletedTrades() {
        List<Trade> trades = List.of(
                trade(0, 1, 100, 101),
                trade(2, 3, 100, 101)
        );
        StrategyPerformanceMetrics grossMetrics = grossCalculator.calculate(List.of(), trades);

        CostAnalysis result = service.calculate(
                trades,
                grossMetrics,
                new TransactionCostSettings(25, 25)
        );

        assertEquals(2, result.completedTrades());
        assertEquals(4, result.transactionSides());
        assertEquals(round(result.grossTotalReturn() - result.netTotalReturn()),
                result.returnReductionPercentagePoints());
        assertTrue(result.netTotalReturn() <= result.grossTotalReturn());
        assertFinite(result);
    }

    @Test
    void costsCanTurnAGrossWinnerIntoANetLossForNetWinRate() {
        List<Trade> trades = List.of(
                trade(0, 1, 100, 100.10),
                trade(2, 3, 100, 110)
        );
        StrategyPerformanceMetrics grossMetrics = grossCalculator.calculate(List.of(), trades);

        CostAnalysis result = service.calculate(
                trades,
                grossMetrics,
                new TransactionCostSettings(10, 0)
        );

        assertEquals(100, result.grossWinRate());
        assertEquals(50, result.netWinRate());
    }

    @Test
    void zeroCompletedTradesIncludingAnExcludedOpenPositionReturnSafeZeros() {
        List<StockData> prices = java.util.stream.IntStream.range(0, 4)
                .mapToObj(index -> new StockData(
                        START.plusDays(index),
                        100 + index,
                        100 + index,
                        100 + index,
                        100 + index,
                        1_000
                ))
                .toList();
        List<Trade> completedTrades = new TradeGenerator().generate(
                prices,
                List.of(0.0, 1.0, 2.0, 3.0),
                List.of(0.0, 2.0, 1.0, 2.0)
        );
        StrategyPerformanceMetrics grossMetrics = grossCalculator.calculate(prices, completedTrades);

        CostAnalysis result = service.calculate(
                completedTrades,
                grossMetrics,
                new TransactionCostSettings(10, 5)
        );

        assertEquals(0, result.completedTrades());
        assertEquals(0, result.transactionSides());
        assertEquals(0, result.grossTotalReturn());
        assertEquals(0, result.netTotalReturn());
        assertEquals(0, result.returnReductionPercentagePoints());
        assertEquals(0, result.netAverageTradeReturn());
        assertEquals(0, result.netWinRate());
        assertFinite(result);
    }

    private Trade trade(int buyDay, int sellDay, double buyPrice, double sellPrice) {
        return new Trade(START.plusDays(buyDay), START.plusDays(sellDay), buyPrice, sellPrice);
    }

    private double round(double value) {
        return Math.round(value * 100.0) / 100.0;
    }

    private void assertFinite(CostAnalysis result) {
        assertTrue(Double.isFinite(result.grossTotalReturn()));
        assertTrue(Double.isFinite(result.netTotalReturn()));
        assertTrue(Double.isFinite(result.returnReductionPercentagePoints()));
        assertTrue(Double.isFinite(result.grossAverageTradeReturn()));
        assertTrue(Double.isFinite(result.netAverageTradeReturn()));
        assertTrue(Double.isFinite(result.grossWinRate()));
        assertTrue(Double.isFinite(result.netWinRate()));
    }
}
