package com.stock.demo.model;

public record CostAnalysis(
        int commissionBpsPerSide,
        int slippageBpsPerSide,
        int totalCostBpsPerSide,
        int roundTripCostBps,
        int completedTrades,
        int transactionSides,
        double grossTotalReturn,
        double netTotalReturn,
        double returnReductionPercentagePoints,
        double grossAverageTradeReturn,
        double netAverageTradeReturn,
        double grossWinRate,
        double netWinRate
) {
}
