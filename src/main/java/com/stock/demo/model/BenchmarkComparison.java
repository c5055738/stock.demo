package com.stock.demo.model;

import java.time.LocalDate;

public record BenchmarkComparison(
        String benchmarkType,
        LocalDate startDate,
        LocalDate endDate,
        int marketDayCount,
        double entryPrice,
        double exitPrice,
        double benchmarkGrossTotalReturn,
        double benchmarkNetTotalReturn,
        double benchmarkVolatility,
        double benchmarkMaxDrawdown,
        double strategyGrossTotalReturn,
        double strategyNetTotalReturn,
        double grossExcessReturnPercentagePoints,
        double netExcessReturnPercentagePoints,
        BenchmarkComparisonOutcome grossComparisonOutcome,
        BenchmarkComparisonOutcome netComparisonOutcome
) {
    public static final String BUY_AND_HOLD = "BUY_AND_HOLD";
}
