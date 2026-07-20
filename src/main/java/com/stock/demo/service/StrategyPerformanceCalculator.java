package com.stock.demo.service;

import com.stock.demo.model.MetricTimeSeriesPoint;
import com.stock.demo.model.StockData;
import com.stock.demo.model.StrategyPerformanceMetrics;
import com.stock.demo.model.Trade;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Service
public class StrategyPerformanceCalculator {

    static final int TRADING_DAYS_PER_YEAR = 252;
    static final int ROLLING_VOLATILITY_WINDOW = 20;

    public StrategyPerformanceMetrics calculate(List<StockData> stockDataList, List<Trade> completedTrades) {
        return calculateMetrics(stockDataList, completedTrades, true);
    }

    StrategyPerformanceMetrics calculateUnroundedMetrics(List<StockData> stockDataList,
                                                          List<Trade> completedTrades) {
        return calculateMetrics(stockDataList, completedTrades, false);
    }

    private StrategyPerformanceMetrics calculateMetrics(List<StockData> stockDataList,
                                                         List<Trade> completedTrades,
                                                         boolean roundScalarMetrics) {
        List<StockData> prices = stockDataList == null ? List.of() : stockDataList;
        List<Trade> trades = completedTrades == null ? List.of() : completedTrades;

        int numberOfTrades = trades.size();
        long winningTrades = trades.stream()
                .filter(trade -> trade.getReturnPercentage() > 0)
                .count();
        double winRate = numberOfTrades == 0 ? 0 : ((double) winningTrades / numberOfTrades) * 100;
        double averageReturn = numberOfTrades == 0
                ? 0
                : trades.stream().mapToDouble(Trade::getReturnPercentage).average().orElse(0);
        double grossTotalReturn = calculateGrossTotalReturn(trades);

        EquityCalculation equityCalculation = buildEquityCalculation(prices, trades);
        double volatility = calculateAnnualisedSampleVolatility(equityCalculation.rawDailyReturns());
        List<MetricTimeSeriesPoint> rollingVolatilitySeries =
                buildRollingVolatilitySeries(equityCalculation.dailyReturnDates(), equityCalculation.rawDailyReturns());
        DrawdownCalculation drawdownCalculation = buildDrawdownCalculation(
                equityCalculation.equityDates(), equityCalculation.rawEquityValues());

        return new StrategyPerformanceMetrics(
                numberOfTrades,
                scalarMetric(winRate, roundScalarMetrics),
                scalarMetric(averageReturn, roundScalarMetrics),
                scalarMetric(grossTotalReturn, roundScalarMetrics),
                scalarMetric(volatility, roundScalarMetrics),
                scalarMetric(drawdownCalculation.maximumDrawdown(), roundScalarMetrics),
                equityCalculation.strategyEquityCurve(),
                equityCalculation.dailyStrategyReturns(),
                drawdownCalculation.drawdownSeries(),
                rollingVolatilitySeries
        );
    }

    private double scalarMetric(double value, boolean roundScalarMetrics) {
        return roundScalarMetrics ? round(value, 2) : value;
    }

    public double calculateGrossTotalReturn(List<Trade> trades) {
        double compoundedGrowth = 1.0;

        for (Trade trade : trades) {
            compoundedGrowth *= 1 + (trade.getReturnPercentage() / 100.0);
        }

        return (compoundedGrowth - 1) * 100;
    }

    private EquityCalculation buildEquityCalculation(List<StockData> prices, List<Trade> trades) {
        if (prices.isEmpty()) {
            return new EquityCalculation(List.of(), List.of(), List.of(), List.of(), List.of(), List.of());
        }

        List<LocalDate> equityDates = new ArrayList<>();
        List<Double> rawEquityValues = new ArrayList<>();
        List<MetricTimeSeriesPoint> strategyEquityCurve = new ArrayList<>();
        List<LocalDate> dailyReturnDates = new ArrayList<>();
        List<Double> rawDailyReturns = new ArrayList<>();
        List<MetricTimeSeriesPoint> dailyStrategyReturns = new ArrayList<>();

        double equity = 100.0;
        StockData firstPrice = prices.get(0);
        equityDates.add(firstPrice.getDate());
        rawEquityValues.add(equity);
        strategyEquityCurve.add(new MetricTimeSeriesPoint(firstPrice.getDate(), round(equity, 4)));

        for (int index = 1; index < prices.size(); index++) {
            StockData previousPrice = prices.get(index - 1);
            StockData currentPrice = prices.get(index);
            double dailyReturn = 0;

            if (isHeldForInterval(currentPrice.getDate(), trades) && previousPrice.getClose() != 0) {
                dailyReturn = (currentPrice.getClose() / previousPrice.getClose()) - 1;
            }

            equity *= 1 + dailyReturn;
            equityDates.add(currentPrice.getDate());
            rawEquityValues.add(equity);
            strategyEquityCurve.add(new MetricTimeSeriesPoint(currentPrice.getDate(), round(equity, 4)));
            dailyReturnDates.add(currentPrice.getDate());
            rawDailyReturns.add(dailyReturn);
            dailyStrategyReturns.add(new MetricTimeSeriesPoint(currentPrice.getDate(), round(dailyReturn * 100, 4)));
        }

        return new EquityCalculation(
                equityDates,
                rawEquityValues,
                strategyEquityCurve,
                dailyReturnDates,
                rawDailyReturns,
                dailyStrategyReturns
        );
    }

    private boolean isHeldForInterval(LocalDate currentDate, List<Trade> trades) {
        return trades.stream().anyMatch(trade ->
                currentDate.isAfter(trade.getBuyDate()) && !currentDate.isAfter(trade.getSellDate()));
    }

    private DrawdownCalculation buildDrawdownCalculation(List<LocalDate> dates, List<Double> equityValues) {
        if (equityValues.isEmpty()) {
            return new DrawdownCalculation(List.of(), 0);
        }

        List<MetricTimeSeriesPoint> drawdownSeries = new ArrayList<>();
        double runningPeak = equityValues.get(0);
        for (int index = 0; index < equityValues.size(); index++) {
            double equity = equityValues.get(index);
            runningPeak = Math.max(runningPeak, equity);
            double drawdown = runningPeak == 0 ? 0 : ((equity / runningPeak) - 1) * 100;
            drawdownSeries.add(new MetricTimeSeriesPoint(dates.get(index), round(drawdown, 4)));
        }

        double maximumDrawdown = calculateMaximumDrawdown(equityValues);
        return new DrawdownCalculation(drawdownSeries, maximumDrawdown);
    }

    private List<MetricTimeSeriesPoint> buildRollingVolatilitySeries(List<LocalDate> dates,
                                                                      List<Double> dailyReturns) {
        List<MetricTimeSeriesPoint> series = new ArrayList<>();

        for (int index = 0; index < dailyReturns.size(); index++) {
            int windowStart = Math.max(0, index - ROLLING_VOLATILITY_WINDOW + 1);
            List<Double> window = dailyReturns.subList(windowStart, index + 1);
            double rollingVolatility = calculateAnnualisedSampleVolatility(window);
            series.add(new MetricTimeSeriesPoint(dates.get(index), round(rollingVolatility, 4)));
        }

        return series;
    }

    public double calculateAnnualisedSampleVolatility(List<Double> dailyReturns) {
        if (dailyReturns.size() < 2) {
            return 0;
        }

        double mean = dailyReturns.stream().mapToDouble(Double::doubleValue).average().orElse(0);
        double squaredDeviations = dailyReturns.stream()
                .mapToDouble(value -> Math.pow(value - mean, 2))
                .sum();
        double sampleVariance = squaredDeviations / (dailyReturns.size() - 1);
        return Math.sqrt(sampleVariance) * Math.sqrt(TRADING_DAYS_PER_YEAR) * 100;
    }

    public double calculateMaximumDrawdown(List<Double> equityValues) {
        if (equityValues.isEmpty()) {
            return 0;
        }

        double runningPeak = equityValues.get(0);
        double maximumDrawdown = 0;
        for (double equity : equityValues) {
            runningPeak = Math.max(runningPeak, equity);
            double drawdown = runningPeak == 0 ? 0 : ((equity / runningPeak) - 1) * 100;
            maximumDrawdown = Math.min(maximumDrawdown, drawdown);
        }
        return maximumDrawdown;
    }

    private double round(double value, int decimalPlaces) {
        double scale = Math.pow(10, decimalPlaces);
        return Math.round(value * scale) / scale;
    }

    private record EquityCalculation(List<LocalDate> equityDates,
                                     List<Double> rawEquityValues,
                                     List<MetricTimeSeriesPoint> strategyEquityCurve,
                                     List<LocalDate> dailyReturnDates,
                                     List<Double> rawDailyReturns,
                                     List<MetricTimeSeriesPoint> dailyStrategyReturns) {
    }

    private record DrawdownCalculation(List<MetricTimeSeriesPoint> drawdownSeries, double maximumDrawdown) {
    }
}
