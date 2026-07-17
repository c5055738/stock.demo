package com.stock.demo.model;

public record OutOfSampleMetrics(
        int numberOfTrades,
        double winRate,
        double averageReturn,
        double grossTotalReturn,
        double volatility,
        double maxDrawdown
) {
    public static OutOfSampleMetrics from(StrategyPerformanceMetrics metrics) {
        return new OutOfSampleMetrics(
                metrics.getNumberOfTrades(),
                metrics.getWinRate(),
                metrics.getAverageReturn(),
                metrics.getGrossTotalReturn(),
                metrics.getVolatility(),
                metrics.getMaxDrawdown()
        );
    }
}
