package com.stock.demo.model;

import java.util.List;
import java.time.LocalDate;

public class BacktestResult {

    private final String symbol;
    private final int shortPeriod;
    private final int longPeriod;
    private final double winRate;
    private final double averageReturn;
    private final double volatility;
    private final double maxDrawdown;
    private final double grossTotalReturn;
    private final int numberOfTrades;
    private final LocalDate startDate;
    private final LocalDate endDate;
    private final List<Trade> trades;
    private final List<MetricTimeSeriesPoint> strategyEquityCurve;
    private final List<MetricTimeSeriesPoint> strategyDrawdownSeries;
    private final List<MetricTimeSeriesPoint> rollingVolatilitySeries;
    private final String explanation;
    private final String warning;

    public BacktestResult(String symbol,
                          int shortPeriod,
                          int longPeriod,
                          StrategyPerformanceMetrics metrics,
                          LocalDate startDate,
                          LocalDate endDate,
                          List<Trade> trades,
                          String explanation,
                          String warning) {
        this.symbol = symbol;
        this.shortPeriod = shortPeriod;
        this.longPeriod = longPeriod;
        this.winRate = metrics.getWinRate();
        this.averageReturn = metrics.getAverageReturn();
        this.volatility = metrics.getVolatility();
        this.maxDrawdown = metrics.getMaxDrawdown();
        this.grossTotalReturn = metrics.getGrossTotalReturn();
        this.numberOfTrades = metrics.getNumberOfTrades();
        this.startDate = startDate;
        this.endDate = endDate;
        this.trades = trades;
        this.strategyEquityCurve = metrics.getStrategyEquityCurve();
        this.strategyDrawdownSeries = metrics.getStrategyDrawdownSeries();
        this.rollingVolatilitySeries = metrics.getRollingVolatilitySeries();
        this.explanation = explanation;
        this.warning = warning;
    }

    public String getSymbol() {
        return symbol;
    }

    public int getShortPeriod() {
        return shortPeriod;
    }

    public int getLongPeriod() {
        return longPeriod;
    }

    public double getWinRate() {
        return winRate;
    }

    public double getAverageReturn() {
        return averageReturn;
    }

    public double getVolatility() {
        return volatility;
    }

    public double getMaxDrawdown() {
        return maxDrawdown;
    }

    public double getGrossTotalReturn() {
        return grossTotalReturn;
    }

    public int getNumberOfTrades() {
        return numberOfTrades;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public LocalDate getEndDate() {
        return endDate;
    }

    public List<Trade> getTrades() {
        return trades;
    }

    public List<MetricTimeSeriesPoint> getStrategyEquityCurve() {
        return strategyEquityCurve;
    }

    public List<MetricTimeSeriesPoint> getStrategyDrawdownSeries() {
        return strategyDrawdownSeries;
    }

    public List<MetricTimeSeriesPoint> getRollingVolatilitySeries() {
        return rollingVolatilitySeries;
    }

    public String getExplanation() {
        return explanation;
    }

    public String getWarning() {
        return warning;
    }
}
