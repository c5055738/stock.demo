package com.stock.demo.service;

import com.stock.demo.model.CostAnalysis;
import com.stock.demo.model.StrategyPerformanceMetrics;
import com.stock.demo.model.Trade;
import com.stock.demo.model.TransactionCostSettings;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class CostAnalysisService {

    private final StrategyPerformanceCalculator strategyPerformanceCalculator;

    public CostAnalysisService(StrategyPerformanceCalculator strategyPerformanceCalculator) {
        this.strategyPerformanceCalculator = strategyPerformanceCalculator;
    }

    public CostAnalysis calculate(List<Trade> completedTrades,
                                  StrategyPerformanceMetrics grossMetrics,
                                  TransactionCostSettings settings) {
        List<Trade> trades = completedTrades == null ? List.of() : List.copyOf(completedTrades);
        List<Double> netTradeReturns = new ArrayList<>();

        for (Trade trade : trades) {
            netTradeReturns.add(netTradeReturn(trade, settings.costRatePerSide()));
        }

        double netTotalReturn = compoundedReturn(netTradeReturns);
        double netAverageTradeReturn = netTradeReturns.stream()
                .mapToDouble(Double::doubleValue)
                .average()
                .orElse(0);
        long winningNetTrades = netTradeReturns.stream().filter(value -> value > 0).count();
        double netWinRate = trades.isEmpty() ? 0 : (double) winningNetTrades / trades.size() * 100;

        double rawGrossTotalReturn = strategyPerformanceCalculator.calculateGrossTotalReturn(trades);
        double roundedNetTotalReturn = roundFinite(netTotalReturn * 100, 2);
        double returnReduction = roundFinite(rawGrossTotalReturn - netTotalReturn * 100, 2);
        if (Math.abs(returnReduction) < 0.005) {
            returnReduction = 0;
        }

        return new CostAnalysis(
                settings.commissionBpsPerSide(),
                settings.slippageBpsPerSide(),
                settings.totalCostBpsPerSide(),
                settings.roundTripCostBps(),
                trades.size(),
                trades.size() * 2,
                grossMetrics.getGrossTotalReturn(),
                roundedNetTotalReturn,
                returnReduction,
                grossMetrics.getAverageReturn(),
                roundFinite(netAverageTradeReturn * 100, 2),
                grossMetrics.getWinRate(),
                roundFinite(netWinRate, 2)
        );
    }

    double netTradeReturn(Trade trade, double costRatePerSide) {
        validateTradePrices(trade);
        double effectiveBuyPrice = trade.getBuyPrice() * (1 + costRatePerSide);
        double effectiveSellPrice = trade.getSellPrice() * (1 - costRatePerSide);
        double netReturn = effectiveSellPrice / effectiveBuyPrice - 1;
        if (!Double.isFinite(netReturn)) {
            throw new IllegalArgumentException("Transaction-cost calculation produced a non-finite value.");
        }
        return netReturn;
    }

    private double compoundedReturn(List<Double> tradeReturns) {
        double growth = 1.0;
        for (double tradeReturn : tradeReturns) {
            growth *= 1 + tradeReturn;
        }
        double result = growth - 1;
        if (!Double.isFinite(result)) {
            throw new IllegalArgumentException("Transaction-cost calculation produced a non-finite value.");
        }
        return result;
    }

    private void validateTradePrices(Trade trade) {
        if (!Double.isFinite(trade.getBuyPrice()) || !Double.isFinite(trade.getSellPrice())
                || trade.getBuyPrice() <= 0 || trade.getSellPrice() < 0) {
            throw new IllegalArgumentException("Completed trades must contain finite positive buy prices and non-negative sell prices.");
        }
    }

    private double roundFinite(double value, int decimalPlaces) {
        if (!Double.isFinite(value)) {
            throw new IllegalArgumentException("Transaction-cost calculation produced a non-finite value.");
        }
        double scale = Math.pow(10, decimalPlaces);
        double rounded = Math.round(value * scale) / scale;
        return rounded == 0 ? 0 : rounded;
    }
}
