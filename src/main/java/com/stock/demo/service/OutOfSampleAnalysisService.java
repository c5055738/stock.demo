package com.stock.demo.service;

import com.stock.demo.model.OutOfSampleAnalysis;
import com.stock.demo.model.OutOfSampleComparison;
import com.stock.demo.model.OutOfSampleMetrics;
import com.stock.demo.model.OutOfSamplePeriod;
import com.stock.demo.model.StockData;
import com.stock.demo.model.StrategyPerformanceMetrics;
import com.stock.demo.model.Trade;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

@Service
public class OutOfSampleAnalysisService {

    private static final int IN_SAMPLE_PERCENT = 70;

    private final MovingAverageCalculator movingAverageCalculator;
    private final TradeGenerator tradeGenerator;
    private final StrategyPerformanceCalculator strategyPerformanceCalculator;
    private final OutOfSampleComparisonCalculator comparisonCalculator;

    public OutOfSampleAnalysisService(MovingAverageCalculator movingAverageCalculator,
                                      TradeGenerator tradeGenerator,
                                      StrategyPerformanceCalculator strategyPerformanceCalculator,
                                      OutOfSampleComparisonCalculator comparisonCalculator) {
        this.movingAverageCalculator = movingAverageCalculator;
        this.tradeGenerator = tradeGenerator;
        this.strategyPerformanceCalculator = strategyPerformanceCalculator;
        this.comparisonCalculator = comparisonCalculator;
    }

    public OutOfSampleAnalysis analyse(List<StockData> selectedMarketData,
                                       int shortPeriod,
                                       int longPeriod) {
        MarketDaySplit split = splitMarketDays(selectedMarketData);
        List<StockData> marketDays = split.allMarketDays();
        int inSampleCount = split.inSample().size();

        if (inSampleCount < longPeriod) {
            return OutOfSampleAnalysis.unavailable(
                    shortPeriod,
                    longPeriod,
                    OutOfSampleAnalysis.INSUFFICIENT_IN_SAMPLE_MARKET_DAYS
            );
        }

        List<StockData> inSampleData = split.inSample();
        List<StockData> outOfSampleData = split.outOfSample();

        StrategyPerformanceMetrics inSampleMetrics = calculateInSampleMetrics(
                inSampleData,
                shortPeriod,
                longPeriod
        );
        StrategyPerformanceMetrics outOfSampleMetrics = calculateOutOfSampleMetrics(
                marketDays,
                inSampleCount,
                outOfSampleData,
                shortPeriod,
                longPeriod
        );

        OutOfSampleMetrics inSampleSummary = OutOfSampleMetrics.from(inSampleMetrics);
        OutOfSampleMetrics outOfSampleSummary = OutOfSampleMetrics.from(outOfSampleMetrics);
        OutOfSampleComparison comparison = comparisonCalculator.calculate(inSampleSummary, outOfSampleSummary);

        return new OutOfSampleAnalysis(
                true,
                null,
                OutOfSampleAnalysis.FIXED_SELECTED_PARAMETERS,
                OutOfSampleAnalysis.TRADING_DAY_COUNT,
                OutOfSampleAnalysis.IN_SAMPLE_RATIO,
                OutOfSampleAnalysis.OUT_OF_SAMPLE_RATIO,
                shortPeriod,
                longPeriod,
                period(inSampleData, inSampleSummary),
                period(outOfSampleData, outOfSampleSummary),
                comparison
        );
    }

    private StrategyPerformanceMetrics calculateInSampleMetrics(List<StockData> inSampleData,
                                                                 int shortPeriod,
                                                                 int longPeriod) {
        List<Double> shortMovingAverage = movingAverageCalculator.calculateMovingAverage(inSampleData, shortPeriod);
        List<Double> longMovingAverage = movingAverageCalculator.calculateMovingAverage(inSampleData, longPeriod);
        List<Trade> trades = tradeGenerator.generate(inSampleData, shortMovingAverage, longMovingAverage);
        return strategyPerformanceCalculator.calculate(inSampleData, trades);
    }

    private StrategyPerformanceMetrics calculateOutOfSampleMetrics(List<StockData> allMarketDays,
                                                                    int inSampleCount,
                                                                    List<StockData> outOfSampleData,
                                                                    int shortPeriod,
                                                                    int longPeriod) {
        int warmUpStartIndex = Math.max(0, inSampleCount - (longPeriod - 1));
        List<StockData> calculationData = List.copyOf(allMarketDays.subList(warmUpStartIndex, allMarketDays.size()));
        LocalDate outOfSampleStart = outOfSampleData.get(0).getDate();

        List<Double> shortMovingAverage = movingAverageCalculator.calculateMovingAverage(calculationData, shortPeriod);
        List<Double> longMovingAverage = movingAverageCalculator.calculateMovingAverage(calculationData, longPeriod);
        List<Trade> trades = tradeGenerator.generate(
                calculationData,
                shortMovingAverage,
                longMovingAverage,
                outOfSampleStart
        );

        return strategyPerformanceCalculator.calculate(outOfSampleData, trades);
    }

    private OutOfSamplePeriod period(List<StockData> marketData, OutOfSampleMetrics metrics) {
        return new OutOfSamplePeriod(
                marketData.get(0).getDate(),
                marketData.get(marketData.size() - 1).getDate(),
                marketData.size(),
                metrics
        );
    }

    private List<StockData> sortedUniqueMarketDays(List<StockData> marketData) {
        Map<LocalDate, StockData> byDate = new TreeMap<>();
        for (StockData data : marketData) {
            byDate.putIfAbsent(data.getDate(), data);
        }
        return List.copyOf(new ArrayList<>(byDate.values()));
    }

    MarketDaySplit splitMarketDays(List<StockData> selectedMarketData) {
        List<StockData> marketDays = sortedUniqueMarketDays(selectedMarketData);
        int splitIndex = (int) ((long) marketDays.size() * IN_SAMPLE_PERCENT / 100);
        return new MarketDaySplit(
                marketDays,
                List.copyOf(marketDays.subList(0, splitIndex)),
                List.copyOf(marketDays.subList(splitIndex, marketDays.size()))
        );
    }

    record MarketDaySplit(List<StockData> allMarketDays,
                          List<StockData> inSample,
                          List<StockData> outOfSample) {
    }
}
