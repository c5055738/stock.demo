package com.stock.demo.service;

import com.stock.demo.model.StockData;
import com.stock.demo.model.Trade;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class RiskAnalysisService {

    public double calculateWinRate(List<Trade> trades) {
        if (trades == null || trades.isEmpty()) {
            return 0;
        }

        long winningTrades = trades.stream()
                .filter(trade -> trade.getReturnPercentage() > 0)
                .count();

        double winRate = ((double) winningTrades / trades.size()) * 100;

        return roundToTwoDecimals(winRate);
    }

    public double calculateAverageReturn(List<Trade> trades) {
        if (trades == null || trades.isEmpty()) {
            return 0;
        }

        double totalReturn = trades.stream()
                .mapToDouble(Trade::getReturnPercentage)
                .sum();

        double averageReturn = totalReturn / trades.size();

        return roundToTwoDecimals(averageReturn);
    }

    public double calculateVolatility(List<StockData> stockDataList) {
        if (stockDataList == null || stockDataList.size() < 2) {
            return 0;
        }

        List<Double> dailyReturns = new ArrayList<>();

        for (int i = 1; i < stockDataList.size(); i++) {
            double previousClose = stockDataList.get(i - 1).getClose();
            double currentClose = stockDataList.get(i).getClose();

            if (previousClose == 0) {
                continue;
            }

            double dailyReturn = ((currentClose - previousClose) / previousClose) * 100;
            dailyReturns.add(dailyReturn);
        }

        if (dailyReturns.isEmpty()) {
            return 0;
        }

        double mean = dailyReturns.stream()
                .mapToDouble(Double::doubleValue)
                .average()
                .orElse(0);

        double variance = dailyReturns.stream()
                .mapToDouble(returnValue -> Math.pow(returnValue - mean, 2))
                .average()
                .orElse(0);

        double volatility = Math.sqrt(variance);

        return roundToTwoDecimals(volatility);
    }

    public double calculateMaxDrawdown(List<StockData> stockDataList) {
        if (stockDataList == null || stockDataList.isEmpty()) {
            return 0;
        }

        double peak = stockDataList.get(0).getClose();
        double maxDrawdown = 0;

        for (StockData data : stockDataList) {
            double close = data.getClose();

            if (close > peak) {
                peak = close;
            }

            double drawdown = ((close - peak) / peak) * 100;

            if (drawdown < maxDrawdown) {
                maxDrawdown = drawdown;
            }
        }

        return roundToTwoDecimals(maxDrawdown);
    }

    private double roundToTwoDecimals(double value) {
        return Math.round(value * 100.0) / 100.0;
    }
}