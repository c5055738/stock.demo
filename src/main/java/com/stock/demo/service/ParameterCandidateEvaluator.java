package com.stock.demo.service;

import com.stock.demo.model.ParameterCandidateEvaluation;
import com.stock.demo.model.StockData;
import com.stock.demo.model.StrategyPerformanceMetrics;
import com.stock.demo.model.Trade;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;

@Service
public class ParameterCandidateEvaluator {

    private final MovingAverageCalculator movingAverageCalculator;
    private final TradeGenerator tradeGenerator;
    private final StrategyPerformanceCalculator strategyPerformanceCalculator;

    public ParameterCandidateEvaluator(MovingAverageCalculator movingAverageCalculator,
                                       TradeGenerator tradeGenerator,
                                       StrategyPerformanceCalculator strategyPerformanceCalculator) {
        this.movingAverageCalculator = movingAverageCalculator;
        this.tradeGenerator = tradeGenerator;
        this.strategyPerformanceCalculator = strategyPerformanceCalculator;
    }

    public ParameterCandidateEvaluation evaluate(List<StockData> calculationData,
                                                 List<StockData> evaluationData,
                                                 LocalDate evaluationStartDate,
                                                 int shortPeriod,
                                                 int longPeriod) {
        validate(calculationData, evaluationData, evaluationStartDate, shortPeriod, longPeriod);

        List<Double> shortMovingAverage = movingAverageCalculator.calculateMovingAverage(
                calculationData,
                shortPeriod
        );
        List<Double> longMovingAverage = movingAverageCalculator.calculateMovingAverage(
                calculationData,
                longPeriod
        );

        return evaluateWithPrecomputedMovingAverages(
                calculationData,
                evaluationData,
                evaluationStartDate,
                shortPeriod,
                longPeriod,
                shortMovingAverage,
                longMovingAverage
        );
    }

    ParameterCandidateEvaluation evaluateWithPrecomputedMovingAverages(
            List<StockData> calculationData,
            List<StockData> evaluationData,
            LocalDate evaluationStartDate,
            int shortPeriod,
            int longPeriod,
            List<Double> shortMovingAverage,
            List<Double> longMovingAverage) {
        validate(calculationData, evaluationData, evaluationStartDate, shortPeriod, longPeriod);
        validateMovingAverage(shortMovingAverage, calculationData.size(), "Short");
        validateMovingAverage(longMovingAverage, calculationData.size(), "Long");

        List<Trade> completedTrades = tradeGenerator.generate(
                calculationData,
                shortMovingAverage,
                longMovingAverage,
                evaluationStartDate
        );
        StrategyPerformanceMetrics metrics = strategyPerformanceCalculator.calculateUnroundedMetrics(
                evaluationData,
                completedTrades
        );

        return new ParameterCandidateEvaluation(
                shortPeriod,
                longPeriod,
                metrics.getNumberOfTrades(),
                metrics.getWinRate(),
                metrics.getAverageReturn(),
                metrics.getGrossTotalReturn(),
                metrics.getVolatility(),
                metrics.getMaxDrawdown()
        );
    }

    private void validateMovingAverage(List<Double> movingAverage,
                                       int expectedSize,
                                       String name) {
        if (movingAverage == null) {
            throw new IllegalArgumentException(name + " moving average must not be null.");
        }
        if (movingAverage.size() != expectedSize) {
            throw new IllegalArgumentException(name + " moving average must match calculation data size.");
        }
    }

    private void validate(List<StockData> calculationData,
                          List<StockData> evaluationData,
                          LocalDate evaluationStartDate,
                          int shortPeriod,
                          int longPeriod) {
        if (shortPeriod < ParameterCandidateEvaluation.MIN_SHORT_PERIOD
                || shortPeriod > ParameterCandidateEvaluation.MAX_SHORT_PERIOD) {
            throw new IllegalArgumentException("Short period must be between 5 and 50.");
        }
        if (longPeriod < ParameterCandidateEvaluation.MIN_LONG_PERIOD
                || longPeriod > ParameterCandidateEvaluation.MAX_LONG_PERIOD) {
            throw new IllegalArgumentException("Long period must be between 20 and 200.");
        }
        if (shortPeriod >= longPeriod) {
            throw new IllegalArgumentException("Short period must be less than long period.");
        }
        if (calculationData == null || calculationData.isEmpty()) {
            throw new IllegalArgumentException("In-Sample calculation data must not be empty.");
        }
        if (evaluationData == null || evaluationData.isEmpty()) {
            throw new IllegalArgumentException("In-Sample evaluation data must not be empty.");
        }
        if (evaluationStartDate == null) {
            throw new IllegalArgumentException("In-Sample evaluation start date must not be null.");
        }
    }
}
