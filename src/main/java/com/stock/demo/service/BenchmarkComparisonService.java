package com.stock.demo.service;

import com.stock.demo.model.BenchmarkComparison;
import com.stock.demo.model.BenchmarkComparisonOutcome;
import com.stock.demo.model.CostAnalysis;
import com.stock.demo.model.StockData;
import com.stock.demo.model.StrategyPerformanceMetrics;
import com.stock.demo.model.TransactionCostSettings;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class BenchmarkComparisonService {

    private final StrategyPerformanceCalculator strategyPerformanceCalculator;

    public BenchmarkComparisonService(StrategyPerformanceCalculator strategyPerformanceCalculator) {
        this.strategyPerformanceCalculator = strategyPerformanceCalculator;
    }

    public BenchmarkComparison calculate(List<StockData> selectedMarketData,
                                         StrategyPerformanceMetrics strategyGrossMetrics,
                                         CostAnalysis costAnalysis,
                                         TransactionCostSettings settings) {
        List<StockData> marketData = List.copyOf(selectedMarketData);
        if (marketData.isEmpty()) {
            throw new IllegalArgumentException("Buy-and-Hold benchmark requires at least one market record.");
        }
        validateMarketPrices(marketData);

        StockData first = marketData.get(0);
        StockData last = marketData.get(marketData.size() - 1);
        double costRatePerSide = settings.costRatePerSide();

        double benchmarkGrossReturn = last.getClose() / first.getClose() - 1;
        double effectiveBuyPrice = first.getClose() * (1 + costRatePerSide);
        double effectiveSellPrice = last.getClose() * (1 - costRatePerSide);
        double benchmarkNetReturn = effectiveSellPrice / effectiveBuyPrice - 1;

        List<Double> dailyReturns = dailyReturns(marketData);
        List<Double> normalizedEquity = marketData.stream()
                .map(data -> data.getClose() / first.getClose() * 100)
                .toList();

        double roundedBenchmarkGrossReturn = roundFinite(benchmarkGrossReturn * 100, 2);
        double roundedBenchmarkNetReturn = roundFinite(benchmarkNetReturn * 100, 2);
        double grossExcessReturn = roundFinite(
                strategyGrossMetrics.getGrossTotalReturn() - roundedBenchmarkGrossReturn,
                2
        );
        double netExcessReturn = roundFinite(
                costAnalysis.netTotalReturn() - roundedBenchmarkNetReturn,
                2
        );

        return new BenchmarkComparison(
                BenchmarkComparison.BUY_AND_HOLD,
                first.getDate(),
                last.getDate(),
                marketData.size(),
                roundFinite(first.getClose(), 4),
                roundFinite(last.getClose(), 4),
                roundedBenchmarkGrossReturn,
                roundedBenchmarkNetReturn,
                roundFinite(strategyPerformanceCalculator.calculateAnnualisedSampleVolatility(dailyReturns), 2),
                roundFinite(strategyPerformanceCalculator.calculateMaximumDrawdown(normalizedEquity), 2),
                strategyGrossMetrics.getGrossTotalReturn(),
                costAnalysis.netTotalReturn(),
                grossExcessReturn,
                netExcessReturn,
                outcome(grossExcessReturn),
                outcome(netExcessReturn)
        );
    }

    private List<Double> dailyReturns(List<StockData> marketData) {
        List<Double> returns = new ArrayList<>();
        for (int index = 1; index < marketData.size(); index++) {
            returns.add(marketData.get(index).getClose() / marketData.get(index - 1).getClose() - 1);
        }
        return returns;
    }

    private BenchmarkComparisonOutcome outcome(double roundedExcessReturn) {
        if (roundedExcessReturn > 0) {
            return BenchmarkComparisonOutcome.OUTPERFORMED;
        }
        if (roundedExcessReturn < 0) {
            return BenchmarkComparisonOutcome.UNDERPERFORMED;
        }
        return BenchmarkComparisonOutcome.EQUAL;
    }

    private void validateMarketPrices(List<StockData> marketData) {
        boolean invalid = marketData.stream()
                .mapToDouble(StockData::getClose)
                .anyMatch(close -> !Double.isFinite(close) || close <= 0);
        if (invalid) {
            throw new IllegalArgumentException("Buy-and-Hold benchmark requires finite positive close prices.");
        }
    }

    private double roundFinite(double value, int decimalPlaces) {
        if (!Double.isFinite(value)) {
            throw new IllegalArgumentException("Benchmark calculation produced a non-finite value.");
        }
        double scale = Math.pow(10, decimalPlaces);
        double rounded = Math.round(value * scale) / scale;
        return rounded == 0 ? 0 : rounded;
    }
}
