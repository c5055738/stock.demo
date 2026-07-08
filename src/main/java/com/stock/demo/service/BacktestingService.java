package com.stock.demo.service;

import com.stock.demo.model.BacktestResult;
import com.stock.demo.model.StockData;
import com.stock.demo.model.Trade;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Service
public class BacktestingService {

    private final CsvLoader csvLoader;
    private final MovingAverageCalculator movingAverageCalculator;
    private final RiskAnalysisService riskAnalysisService;
    private final ExplanationService explanationService;

    public BacktestingService(CsvLoader csvLoader,
                              MovingAverageCalculator movingAverageCalculator,
                              RiskAnalysisService riskAnalysisService,
                              ExplanationService explanationService) {
        this.csvLoader = csvLoader;
        this.movingAverageCalculator = movingAverageCalculator;
        this.riskAnalysisService = riskAnalysisService;
        this.explanationService = explanationService;
    }

    public BacktestResult runBacktest(String symbol, int shortPeriod, int longPeriod) {
        return runBacktest(symbol, shortPeriod, longPeriod, null, null);
    }

    public BacktestResult runBacktest(String symbol, int shortPeriod, int longPeriod, LocalDate startDate, LocalDate endDate) {
        validatePeriods(shortPeriod, longPeriod);

        String cleanedSymbol = symbol.toUpperCase();
        String filename = cleanedSymbol + ".csv";

        List<StockData> allStockData = csvLoader.loadStockData(filename);
        validateDateRange(startDate, endDate, allStockData);

        LocalDate appliedStartDate = startDate != null ? startDate : allStockData.get(0).getDate();
        LocalDate appliedEndDate = endDate != null ? endDate : allStockData.get(allStockData.size() - 1).getDate();
        List<StockData> stockDataList = filterStockDataByDateRange(allStockData, appliedStartDate, appliedEndDate);

        if (stockDataList.size() < longPeriod) {
            throw new RuntimeException("The selected date range is too short for the selected long moving average period.");
        }

        List<Double> shortMovingAverage =
                movingAverageCalculator.calculateMovingAverage(stockDataList, shortPeriod);

        List<Double> longMovingAverage =
                movingAverageCalculator.calculateMovingAverage(stockDataList, longPeriod);

        List<Trade> trades = generateTrades(stockDataList, shortMovingAverage, longMovingAverage);

        double winRate = riskAnalysisService.calculateWinRate(trades);
        double averageReturn = riskAnalysisService.calculateAverageReturn(trades);
        double volatility = riskAnalysisService.calculateVolatility(stockDataList);
        double maxDrawdown = riskAnalysisService.calculateMaxDrawdown(stockDataList);

        String explanation = explanationService.generateExplanation(
                cleanedSymbol,
                shortPeriod,
                longPeriod,
                winRate,
                averageReturn,
                volatility,
                maxDrawdown,
                trades.size()
        );

        String warning = explanationService.generateBehaviouralWarning(
                winRate,
                averageReturn,
                volatility,
                maxDrawdown,
                trades.size()
        );

        return new BacktestResult(
                cleanedSymbol,
                shortPeriod,
                longPeriod,
                winRate,
                averageReturn,
                volatility,
                maxDrawdown,
                trades.size(),
                appliedStartDate,
                appliedEndDate,
                trades,
                explanation,
                warning
        );
    }

    private List<Trade> generateTrades(List<StockData> stockDataList,
                                       List<Double> shortMovingAverage,
                                       List<Double> longMovingAverage) {

        List<Trade> trades = new ArrayList<>();

        boolean holding = false;
        StockData buyData = null;

        for (int i = 1; i < stockDataList.size(); i++) {
            Double previousShortMA = shortMovingAverage.get(i - 1);
            Double previousLongMA = longMovingAverage.get(i - 1);
            Double currentShortMA = shortMovingAverage.get(i);
            Double currentLongMA = longMovingAverage.get(i);

            if (previousShortMA == null || previousLongMA == null ||
                    currentShortMA == null || currentLongMA == null) {
                continue;
            }

            boolean buySignal = previousShortMA <= previousLongMA && currentShortMA > currentLongMA;
            boolean sellSignal = previousShortMA >= previousLongMA && currentShortMA < currentLongMA;

            if (!holding && buySignal) {
                holding = true;
                buyData = stockDataList.get(i);
            } else if (holding && sellSignal) {
                StockData sellData = stockDataList.get(i);

                if (buyData != null && sellData.getDate().isAfter(buyData.getDate())) {
                    Trade trade = new Trade(
                            buyData.getDate(),
                            sellData.getDate(),
                            buyData.getClose(),
                            sellData.getClose()
                    );

                    trades.add(trade);
                }

                holding = false;
                buyData = null;
            }
        }

        if (holding && buyData != null) {
            StockData lastData = stockDataList.get(stockDataList.size() - 1);

            if (lastData.getDate().isAfter(buyData.getDate())) {
                Trade finalTrade = new Trade(
                        buyData.getDate(),
                        lastData.getDate(),
                        buyData.getClose(),
                        lastData.getClose()
                );

                trades.add(finalTrade);
            }
        }

        return trades;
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
