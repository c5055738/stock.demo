package com.stock.demo.model;

import java.util.List;

public class StrategyPerformanceMetrics {

    private final int numberOfTrades;
    private final double winRate;
    private final double averageReturn;
    private final double grossTotalReturn;
    private final double volatility;
    private final double maxDrawdown;
    private final List<MetricTimeSeriesPoint> strategyEquityCurve;
    private final List<MetricTimeSeriesPoint> dailyStrategyReturns;
    private final List<MetricTimeSeriesPoint> strategyDrawdownSeries;
    private final List<MetricTimeSeriesPoint> rollingVolatilitySeries;

    public StrategyPerformanceMetrics(int numberOfTrades,
                                      double winRate,
                                      double averageReturn,
                                      double grossTotalReturn,
                                      double volatility,
                                      double maxDrawdown,
                                      List<MetricTimeSeriesPoint> strategyEquityCurve,
                                      List<MetricTimeSeriesPoint> dailyStrategyReturns,
                                      List<MetricTimeSeriesPoint> strategyDrawdownSeries,
                                      List<MetricTimeSeriesPoint> rollingVolatilitySeries) {
        this.numberOfTrades = numberOfTrades;
        this.winRate = winRate;
        this.averageReturn = averageReturn;
        this.grossTotalReturn = grossTotalReturn;
        this.volatility = volatility;
        this.maxDrawdown = maxDrawdown;
        this.strategyEquityCurve = List.copyOf(strategyEquityCurve);
        this.dailyStrategyReturns = List.copyOf(dailyStrategyReturns);
        this.strategyDrawdownSeries = List.copyOf(strategyDrawdownSeries);
        this.rollingVolatilitySeries = List.copyOf(rollingVolatilitySeries);
    }

    public int getNumberOfTrades() {
        return numberOfTrades;
    }

    public double getWinRate() {
        return winRate;
    }

    public double getAverageReturn() {
        return averageReturn;
    }

    public double getGrossTotalReturn() {
        return grossTotalReturn;
    }

    public double getVolatility() {
        return volatility;
    }

    public double getMaxDrawdown() {
        return maxDrawdown;
    }

    public List<MetricTimeSeriesPoint> getStrategyEquityCurve() {
        return strategyEquityCurve;
    }

    public List<MetricTimeSeriesPoint> getDailyStrategyReturns() {
        return dailyStrategyReturns;
    }

    public List<MetricTimeSeriesPoint> getStrategyDrawdownSeries() {
        return strategyDrawdownSeries;
    }

    public List<MetricTimeSeriesPoint> getRollingVolatilitySeries() {
        return rollingVolatilitySeries;
    }
}
