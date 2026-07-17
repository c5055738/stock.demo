package com.stock.demo.model;

import java.time.LocalDate;
import java.util.List;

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
    private final List<MarketPricePoint> marketPriceSeries;
    private final List<MetricTimeSeriesPoint> shortMovingAverageSeries;
    private final List<MetricTimeSeriesPoint> longMovingAverageSeries;
    private final List<TradeSignalPoint> tradeSignals;
    private final OutOfSampleAnalysis outOfSampleAnalysis;
    private final CostAnalysis costAnalysis;
    private final BenchmarkComparison benchmarkComparison;
    private final String explanation;
    private final String warning;

    public BacktestResult(String symbol,
                          int shortPeriod,
                          int longPeriod,
                          StrategyPerformanceMetrics metrics,
                          BacktestChartData chartData,
                          LocalDate startDate,
                          LocalDate endDate,
                          List<Trade> trades,
                          OutOfSampleAnalysis outOfSampleAnalysis,
                          CostAnalysis costAnalysis,
                          BenchmarkComparison benchmarkComparison,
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
        this.marketPriceSeries = chartData.marketPriceSeries();
        this.shortMovingAverageSeries = chartData.shortMovingAverageSeries();
        this.longMovingAverageSeries = chartData.longMovingAverageSeries();
        this.tradeSignals = chartData.tradeSignals();
        this.outOfSampleAnalysis = outOfSampleAnalysis;
        this.costAnalysis = costAnalysis;
        this.benchmarkComparison = benchmarkComparison;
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

    public List<MarketPricePoint> getMarketPriceSeries() {
        return marketPriceSeries;
    }

    public List<MetricTimeSeriesPoint> getShortMovingAverageSeries() {
        return shortMovingAverageSeries;
    }

    public List<MetricTimeSeriesPoint> getLongMovingAverageSeries() {
        return longMovingAverageSeries;
    }

    public List<TradeSignalPoint> getTradeSignals() {
        return tradeSignals;
    }

    public OutOfSampleAnalysis getOutOfSampleAnalysis() {
        return outOfSampleAnalysis;
    }

    public CostAnalysis getCostAnalysis() {
        return costAnalysis;
    }

    public BenchmarkComparison getBenchmarkComparison() {
        return benchmarkComparison;
    }

    public String getExplanation() {
        return explanation;
    }

    public String getWarning() {
        return warning;
    }
}
