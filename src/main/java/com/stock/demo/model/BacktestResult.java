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
    private final int numberOfTrades;
    private final LocalDate startDate;
    private final LocalDate endDate;
    private final List<Trade> trades;
    private final String explanation;
    private final String warning;

    public BacktestResult(String symbol,
                          int shortPeriod,
                          int longPeriod,
                          double winRate,
                          double averageReturn,
                          double volatility,
                          double maxDrawdown,
                          int numberOfTrades,
                          LocalDate startDate,
                          LocalDate endDate,
                          List<Trade> trades,
                          String explanation,
                          String warning) {
        this.symbol = symbol;
        this.shortPeriod = shortPeriod;
        this.longPeriod = longPeriod;
        this.winRate = winRate;
        this.averageReturn = averageReturn;
        this.volatility = volatility;
        this.maxDrawdown = maxDrawdown;
        this.numberOfTrades = numberOfTrades;
        this.startDate = startDate;
        this.endDate = endDate;
        this.trades = trades;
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

    public String getExplanation() {
        return explanation;
    }

    public String getWarning() {
        return warning;
    }
}
