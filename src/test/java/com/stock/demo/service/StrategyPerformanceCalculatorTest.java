package com.stock.demo.service;

import com.stock.demo.model.MetricTimeSeriesPoint;
import com.stock.demo.model.StockData;
import com.stock.demo.model.StrategyPerformanceMetrics;
import com.stock.demo.model.Trade;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StrategyPerformanceCalculatorTest {

    private static final LocalDate START = LocalDate.of(2024, 1, 2);
    private final StrategyPerformanceCalculator calculator = new StrategyPerformanceCalculator();

    @Test
    void noTradesReturnZeroMetricsWithoutNaNOrInfinity() {
        StrategyPerformanceMetrics metrics = calculator.calculate(List.of(), List.of());

        assertEquals(0, metrics.getNumberOfTrades());
        assertEquals(0, metrics.getWinRate());
        assertEquals(0, metrics.getAverageReturn());
        assertEquals(0, metrics.getGrossTotalReturn());
        assertEquals(0, metrics.getVolatility());
        assertEquals(0, metrics.getMaxDrawdown());
        assertTrue(metrics.getStrategyEquityCurve().isEmpty());
        assertTrue(metrics.getStrategyDrawdownSeries().isEmpty());
        assertTrue(metrics.getRollingVolatilitySeries().isEmpty());
    }

    @Test
    void oneWinningCompletedTradeProducesCanonicalTradeMetrics() {
        List<StockData> prices = prices(100, 100, 110);
        Trade trade = new Trade(START.plusDays(1), START.plusDays(2), 100, 110);

        StrategyPerformanceMetrics metrics = calculator.calculate(prices, List.of(trade));

        assertEquals(1, metrics.getNumberOfTrades());
        assertEquals(100, metrics.getWinRate());
        assertEquals(10, metrics.getAverageReturn());
        assertEquals(10, metrics.getGrossTotalReturn());
    }

    @Test
    void winningAndLosingTradesCalculateWinRateFromCompletedTrades() {
        List<Trade> trades = List.of(
                trade(0, 1, 100, 110),
                trade(2, 3, 100, 90)
        );

        StrategyPerformanceMetrics metrics = calculator.calculate(List.of(), trades);

        assertEquals(2, metrics.getNumberOfTrades());
        assertEquals(50, metrics.getWinRate());
    }

    @Test
    void breakEvenTradeDoesNotCountAsAWin() {
        List<Trade> trades = List.of(
                trade(0, 1, 100, 110),
                trade(2, 3, 100, 100)
        );

        StrategyPerformanceMetrics metrics = calculator.calculate(List.of(), trades);

        assertEquals(2, metrics.getNumberOfTrades());
        assertEquals(50, metrics.getWinRate());
    }

    @Test
    void averageReturnIsArithmeticMeanOfCompletedTradeReturns() {
        List<Trade> trades = List.of(
                trade(0, 1, 100, 110),
                trade(2, 3, 100, 120)
        );

        StrategyPerformanceMetrics metrics = calculator.calculate(List.of(), trades);

        assertEquals(15, metrics.getAverageReturn());
    }

    @Test
    void grossTotalReturnCompoundsCompletedTradeReturns() {
        List<Trade> trades = List.of(
                trade(0, 1, 100, 110),
                trade(2, 3, 100, 90)
        );

        StrategyPerformanceMetrics metrics = calculator.calculate(List.of(), trades);

        assertEquals(-1, metrics.getGrossTotalReturn());
    }

    @Test
    void flatEquityHasZeroVolatilityAndZeroMaximumDrawdown() {
        List<StockData> prices = prices(100, 100, 100, 100);
        Trade trade = new Trade(START, START.plusDays(3), 100, 100);

        StrategyPerformanceMetrics metrics = calculator.calculate(prices, List.of(trade));

        assertEquals(0, metrics.getVolatility());
        assertEquals(0, metrics.getMaxDrawdown());
        assertTrue(metrics.getStrategyDrawdownSeries().stream().allMatch(point -> point.value() == 0));
    }

    @Test
    void maximumDrawdownUsesDailyStrategyEquityCurve() {
        List<StockData> prices = prices(100, 120, 90, 100);
        Trade trade = new Trade(START, START.plusDays(3), 100, 100);

        StrategyPerformanceMetrics metrics = calculator.calculate(prices, List.of(trade));

        assertEquals(-25, metrics.getMaxDrawdown());
        assertEquals(List.of(0.0, 0.0, -25.0, -16.6667), values(metrics.getStrategyDrawdownSeries()));
    }

    @Test
    void volatilityUsesAnnualisedSampleStandardDeviationOfDailyStrategyReturns() {
        List<Double> dailyReturns = List.of(0.01, -0.01, 0.02);
        List<StockData> prices = pricesFromReturns(100, dailyReturns);
        Trade trade = new Trade(START, START.plusDays(3), 100, prices.get(3).getClose());

        StrategyPerformanceMetrics metrics = calculator.calculate(prices, List.of(trade));
        double expected = round(annualisedSampleVolatility(dailyReturns), 2);

        assertEquals(expected, metrics.getVolatility());
    }

    @Test
    void rollingVolatilityUsesAtMostTwentyTradingDayReturns() {
        List<Double> dailyReturns = new ArrayList<>();
        dailyReturns.add(0.50);
        for (int index = 0; index < 20; index++) {
            dailyReturns.add(index % 2 == 0 ? 0.01 : -0.01);
        }
        List<StockData> prices = pricesFromReturns(100, dailyReturns);
        Trade trade = new Trade(START, START.plusDays(21), 100, prices.get(21).getClose());

        StrategyPerformanceMetrics metrics = calculator.calculate(prices, List.of(trade));
        List<MetricTimeSeriesPoint> series = metrics.getRollingVolatilitySeries();
        double expectedLastValue = round(annualisedSampleVolatility(dailyReturns.subList(1, 21)), 4);

        assertEquals(21, series.size());
        assertEquals(0, series.get(0).value());
        assertEquals(expectedLastValue, series.get(20).value());
    }

    @Test
    void returnsAreZeroOutsideCompletedTradeHoldingIntervals() {
        List<StockData> prices = prices(100, 110, 121, 133.1, 146.41);
        Trade completedTrade = new Trade(START.plusDays(1), START.plusDays(3), 110, 133.1);

        StrategyPerformanceMetrics metrics = calculator.calculate(prices, List.of(completedTrade));

        assertEquals(List.of(0.0, 10.0, 10.0, 0.0), values(metrics.getDailyStrategyReturns()));
        assertEquals(121.0, metrics.getStrategyEquityCurve().get(4).value());
    }

    @Test
    void publicCalculateContinuesToRoundHeadlineScalarsToTwoDecimals() {
        List<StockData> precisionPrices = prices(100, 101.2345, 99.8765, 100.5678);
        Trade trade = new Trade(START, START.plusDays(3), 100, 100.5678);
        StrategyPerformanceMetrics unrounded = calculator.calculateUnroundedMetrics(
                precisionPrices,
                List.of(trade)
        );

        StrategyPerformanceMetrics rounded = calculator.calculate(precisionPrices, List.of(trade));

        assertEquals(100, rounded.getWinRate());
        assertEquals(0.57, rounded.getAverageReturn());
        assertEquals(0.57, rounded.getGrossTotalReturn());
        assertEquals(round(unrounded.getVolatility(), 2), rounded.getVolatility());
        assertEquals(round(unrounded.getMaxDrawdown(), 2), rounded.getMaxDrawdown());
    }

    @Test
    void packagePrivateCalculationRetainsAdditionalScalarPrecision() {
        List<StockData> precisionPrices = prices(100, 101.2345, 99.8765, 100.5678);
        Trade trade = new Trade(START, START.plusDays(3), 100, 100.5678);

        StrategyPerformanceMetrics unrounded = calculator.calculateUnroundedMetrics(
                precisionPrices,
                List.of(trade)
        );
        StrategyPerformanceMetrics rounded = calculator.calculate(precisionPrices, List.of(trade));

        assertEquals(0.5678, unrounded.getGrossTotalReturn(), 1.0e-10);
        assertEquals(0.5678, unrounded.getAverageReturn(), 1.0e-10);
        assertEquals(round(unrounded.getGrossTotalReturn(), 2), rounded.getGrossTotalReturn());
        assertEquals(round(unrounded.getVolatility(), 2), rounded.getVolatility());
        assertEquals(round(unrounded.getMaxDrawdown(), 2), rounded.getMaxDrawdown());
        assertTrue(Math.abs(unrounded.getGrossTotalReturn() - rounded.getGrossTotalReturn()) > 1.0e-6);
        assertTrue(Math.abs(unrounded.getVolatility() - rounded.getVolatility()) > 1.0e-6);
        assertTrue(Math.abs(unrounded.getMaxDrawdown() - rounded.getMaxDrawdown()) > 1.0e-6);
    }

    private Trade trade(int buyDay, int sellDay, double buyPrice, double sellPrice) {
        return new Trade(START.plusDays(buyDay), START.plusDays(sellDay), buyPrice, sellPrice);
    }

    private List<StockData> prices(double... closes) {
        List<StockData> prices = new ArrayList<>();
        for (int index = 0; index < closes.length; index++) {
            prices.add(stockData(START.plusDays(index), closes[index]));
        }
        return prices;
    }

    private List<StockData> pricesFromReturns(double initialClose, List<Double> dailyReturns) {
        List<StockData> prices = new ArrayList<>();
        double close = initialClose;
        prices.add(stockData(START, close));
        for (int index = 0; index < dailyReturns.size(); index++) {
            close *= 1 + dailyReturns.get(index);
            prices.add(stockData(START.plusDays(index + 1), close));
        }
        return prices;
    }

    private StockData stockData(LocalDate date, double close) {
        return new StockData(date, close, close, close, close, 1_000);
    }

    private List<Double> values(List<MetricTimeSeriesPoint> points) {
        return points.stream().map(MetricTimeSeriesPoint::value).toList();
    }

    private double annualisedSampleVolatility(List<Double> values) {
        if (values.size() < 2) {
            return 0;
        }
        double mean = values.stream().mapToDouble(Double::doubleValue).average().orElse(0);
        double variance = values.stream().mapToDouble(value -> Math.pow(value - mean, 2)).sum() / (values.size() - 1);
        return Math.sqrt(variance) * Math.sqrt(252) * 100;
    }

    private double round(double value, int decimalPlaces) {
        double scale = Math.pow(10, decimalPlaces);
        return Math.round(value * scale) / scale;
    }
}
