package com.stock.demo.service;

import com.stock.demo.model.BacktestResult;
import com.stock.demo.model.BacktestChartData;
import com.stock.demo.model.BenchmarkComparison;
import com.stock.demo.model.CostAnalysis;
import com.stock.demo.model.OutOfSampleAnalysis;
import com.stock.demo.model.StockData;
import com.stock.demo.model.StrategyPerformanceMetrics;
import com.stock.demo.model.Trade;
import com.stock.demo.model.TransactionCostSettings;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;

@Service
public class BacktestingService {

    private final CsvLoader csvLoader;
    private final MovingAverageCalculator movingAverageCalculator;
    private final RiskAnalysisService riskAnalysisService;
    private final ExplanationService explanationService;
    private final StrategyPerformanceCalculator strategyPerformanceCalculator;
    private final BacktestChartDataBuilder backtestChartDataBuilder;
    private final TradeGenerator tradeGenerator;
    private final OutOfSampleAnalysisService outOfSampleAnalysisService;
    private final CostAnalysisService costAnalysisService;
    private final BenchmarkComparisonService benchmarkComparisonService;

    public BacktestingService(CsvLoader csvLoader,
                              MovingAverageCalculator movingAverageCalculator,
                              RiskAnalysisService riskAnalysisService,
                              ExplanationService explanationService,
                              StrategyPerformanceCalculator strategyPerformanceCalculator,
                              BacktestChartDataBuilder backtestChartDataBuilder,
                              TradeGenerator tradeGenerator,
                              OutOfSampleAnalysisService outOfSampleAnalysisService,
                              CostAnalysisService costAnalysisService,
                              BenchmarkComparisonService benchmarkComparisonService) {
        this.csvLoader = csvLoader;
        this.movingAverageCalculator = movingAverageCalculator;
        this.riskAnalysisService = riskAnalysisService;
        this.explanationService = explanationService;
        this.strategyPerformanceCalculator = strategyPerformanceCalculator;
        this.backtestChartDataBuilder = backtestChartDataBuilder;
        this.tradeGenerator = tradeGenerator;
        this.outOfSampleAnalysisService = outOfSampleAnalysisService;
        this.costAnalysisService = costAnalysisService;
        this.benchmarkComparisonService = benchmarkComparisonService;
    }

    public BacktestResult runBacktest(String symbol, int shortPeriod, int longPeriod) {
        return runBacktest(symbol, shortPeriod, longPeriod, null, null, TransactionCostSettings.ZERO);
    }

    public BacktestResult runBacktest(String symbol, int shortPeriod, int longPeriod, LocalDate startDate, LocalDate endDate) {
        return runBacktest(symbol, shortPeriod, longPeriod, startDate, endDate, TransactionCostSettings.ZERO);
    }

    public BacktestResult runBacktest(String symbol,
                                      int shortPeriod,
                                      int longPeriod,
                                      LocalDate startDate,
                                      LocalDate endDate,
                                      TransactionCostSettings costSettings) {
        validatePeriods(shortPeriod, longPeriod);

        List<StockData> stockDataList = loadSelectedMarketData(symbol, startDate, endDate);

        if (stockDataList.size() < longPeriod) {
            throw new RuntimeException("The selected date range is too short for the selected long moving average period.");
        }

        String cleanedSymbol = symbol.toUpperCase();
        LocalDate appliedStartDate = startDate != null ? startDate : stockDataList.get(0).getDate();
        LocalDate appliedEndDate = endDate != null ? endDate : stockDataList.get(stockDataList.size() - 1).getDate();

        List<Double> shortMovingAverage =
                movingAverageCalculator.calculateMovingAverage(stockDataList, shortPeriod);

        List<Double> longMovingAverage =
                movingAverageCalculator.calculateMovingAverage(stockDataList, longPeriod);

        List<Trade> trades = tradeGenerator.generate(stockDataList, shortMovingAverage, longMovingAverage);
        StrategyPerformanceMetrics metrics = strategyPerformanceCalculator.calculate(stockDataList, trades);
        BacktestChartData chartData = backtestChartDataBuilder.build(
                stockDataList,
                shortMovingAverage,
                longMovingAverage,
                trades
        );

        String explanation = explanationService.generateExplanation(
                cleanedSymbol,
                shortPeriod,
                longPeriod,
                metrics
        );

        String warning = riskAnalysisService.generateBehaviouralWarning(metrics);
        OutOfSampleAnalysis outOfSampleAnalysis = outOfSampleAnalysisService.analyse(
                stockDataList,
                shortPeriod,
                longPeriod
        );
        CostAnalysis costAnalysis = costAnalysisService.calculate(trades, metrics, costSettings);
        BenchmarkComparison benchmarkComparison = benchmarkComparisonService.calculate(
                stockDataList,
                metrics,
                costAnalysis,
                costSettings
        );

        return new BacktestResult(
                cleanedSymbol,
                shortPeriod,
                longPeriod,
                metrics,
                chartData,
                appliedStartDate,
                appliedEndDate,
                trades,
                outOfSampleAnalysis,
                costAnalysis,
                benchmarkComparison,
                explanation,
                warning
        );
    }

    public List<StockData> loadSelectedMarketData(
            String symbol,
            LocalDate startDate,
            LocalDate endDate
    ) {
        String cleanedSymbol = symbol.toUpperCase();
        String filename = cleanedSymbol + ".csv";

        List<StockData> allStockData = csvLoader.loadStockData(filename);
        validateDateRange(startDate, endDate, allStockData);

        LocalDate appliedStartDate = startDate != null ? startDate : allStockData.get(0).getDate();
        LocalDate appliedEndDate = endDate != null ? endDate : allStockData.get(allStockData.size() - 1).getDate();
        return filterStockDataByDateRange(allStockData, appliedStartDate, appliedEndDate);
    }

    private void validatePeriods(int shortPeriod, int longPeriod) {
        if (shortPeriod <= 0 || longPeriod <= 0) {
            throw new IllegalArgumentException("Moving average periods must be greater than 0.");
        }

        if (shortPeriod >= longPeriod) {
            throw new IllegalArgumentException("Short moving average period must be smaller than long moving average period.");
        }
    }

    private void validateDateRange(LocalDate startDate, LocalDate endDate, List<StockData> stockDataList) {
        if (stockDataList == null || stockDataList.isEmpty()) {
            throw new RuntimeException("No stock data is available for the selected symbol.");
        }

        if (startDate != null && endDate != null && startDate.isAfter(endDate)) {
            throw new IllegalArgumentException("Start date must be on or before end date.");
        }

        LocalDate earliestDate = stockDataList.get(0).getDate();
        LocalDate latestDate = stockDataList.get(stockDataList.size() - 1).getDate();

        if (startDate != null && startDate.isBefore(earliestDate)) {
            throw new IllegalArgumentException("Start date must be within the available CSV date range.");
        }

        if (endDate != null && endDate.isAfter(latestDate)) {
            throw new IllegalArgumentException("End date must be within the available CSV date range.");
        }
    }

    private List<StockData> filterStockDataByDateRange(List<StockData> stockDataList, LocalDate startDate, LocalDate endDate) {
        if (startDate == null && endDate == null) {
            return stockDataList;
        }

        return stockDataList.stream()
                .filter(stockData -> startDate == null || !stockData.getDate().isBefore(startDate))
                .filter(stockData -> endDate == null || !stockData.getDate().isAfter(endDate))
                .toList();
    }
}
