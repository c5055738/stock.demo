package com.stock.demo.service;

import com.stock.demo.model.ParameterCandidateEvaluation;
import com.stock.demo.model.ParameterGridSearchResult;
import com.stock.demo.model.StockData;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class SequentialParameterGridSearchService {

    public static final int COMMON_WARM_UP_MARKET_DAYS = 200;
    public static final int REQUIRED_IN_SAMPLE_MARKET_DAYS = COMMON_WARM_UP_MARKET_DAYS + 1;
    public static final int EXPECTED_COMBINATION_COUNT = 7_830;
    public static final String INSUFFICIENT_IN_SAMPLE_MARKET_DAYS = "INSUFFICIENT_IN_SAMPLE_MARKET_DAYS";
    public static final String NO_OUT_OF_SAMPLE_MARKET_DAYS = "NO_OUT_OF_SAMPLE_MARKET_DAYS";

    private final ParameterAnalysisDataSplitter dataSplitter;
    private final ParameterCandidateEvaluator candidateEvaluator;
    private final MovingAverageCalculator movingAverageCalculator;

    public SequentialParameterGridSearchService(ParameterAnalysisDataSplitter dataSplitter,
                                                ParameterCandidateEvaluator candidateEvaluator,
                                                MovingAverageCalculator movingAverageCalculator) {
        this.dataSplitter = dataSplitter;
        this.candidateEvaluator = candidateEvaluator;
        this.movingAverageCalculator = movingAverageCalculator;
    }

    public ParameterGridSearchResult search(List<StockData> selectedMarketData) {
        ParameterAnalysisDataSplitter.MarketDataSplit split = dataSplitter.split(selectedMarketData);

        if (!split.hasOutOfSampleData()) {
            return unavailable(split, NO_OUT_OF_SAMPLE_MARKET_DAYS);
        }
        if (!split.hasSufficientInSampleData(REQUIRED_IN_SAMPLE_MARKET_DAYS)) {
            return unavailable(split, INSUFFICIENT_IN_SAMPLE_MARKET_DAYS);
        }

        List<StockData> calculationData = split.inSampleData();
        List<StockData> evaluationData = List.copyOf(
                calculationData.subList(COMMON_WARM_UP_MARKET_DAYS, calculationData.size())
        );
        LocalDate evaluationStartDate = calculationData.get(COMMON_WARM_UP_MARKET_DAYS).getDate();
        Map<Integer, List<Double>> movingAverages = precomputeMovingAverages(calculationData);
        List<ParameterCandidateEvaluation> candidates = new ArrayList<>(EXPECTED_COMBINATION_COUNT);

        for (int shortPeriod = ParameterCandidateEvaluation.MIN_SHORT_PERIOD;
             shortPeriod <= ParameterCandidateEvaluation.MAX_SHORT_PERIOD;
             shortPeriod++) {
            for (int longPeriod = ParameterCandidateEvaluation.MIN_LONG_PERIOD;
                 longPeriod <= ParameterCandidateEvaluation.MAX_LONG_PERIOD;
                longPeriod++) {
                if (shortPeriod < longPeriod) {
                    candidates.add(candidateEvaluator.evaluateWithPrecomputedMovingAverages(
                            calculationData,
                            evaluationData,
                            evaluationStartDate,
                            shortPeriod,
                            longPeriod,
                            movingAverages.get(shortPeriod),
                            movingAverages.get(longPeriod)
                    ));
                }
            }
        }

        if (candidates.size() != EXPECTED_COMBINATION_COUNT) {
            throw new IllegalStateException("Fixed parameter space must produce exactly 7,830 combinations.");
        }

        return new ParameterGridSearchResult(
                true,
                null,
                candidates.size(),
                split.allMarketData().size(),
                split.inSampleData().size(),
                split.outOfSampleData().size(),
                COMMON_WARM_UP_MARKET_DAYS,
                evaluationData.size(),
                firstDate(split.inSampleData()),
                evaluationStartDate,
                lastDate(split.inSampleData()),
                firstDate(split.outOfSampleData()),
                lastDate(split.outOfSampleData()),
                candidates
        );
    }

    private Map<Integer, List<Double>> precomputeMovingAverages(List<StockData> calculationData) {
        Map<Integer, List<Double>> movingAverages = new LinkedHashMap<>();
        for (int period = ParameterCandidateEvaluation.MIN_SHORT_PERIOD;
             period <= ParameterCandidateEvaluation.MAX_LONG_PERIOD;
             period++) {
            List<Double> movingAverage = movingAverageCalculator.calculateMovingAverage(calculationData, period);
            movingAverages.put(period, Collections.unmodifiableList(movingAverage));
        }
        return Collections.unmodifiableMap(movingAverages);
    }

    private ParameterGridSearchResult unavailable(ParameterAnalysisDataSplitter.MarketDataSplit split,
                                                  String reason) {
        return new ParameterGridSearchResult(
                false,
                reason,
                0,
                split.allMarketData().size(),
                split.inSampleData().size(),
                split.outOfSampleData().size(),
                0,
                0,
                firstDate(split.inSampleData()),
                null,
                lastDate(split.inSampleData()),
                firstDate(split.outOfSampleData()),
                lastDate(split.outOfSampleData()),
                List.of()
        );
    }

    private LocalDate firstDate(List<StockData> marketData) {
        return marketData.isEmpty() ? null : marketData.get(0).getDate();
    }

    private LocalDate lastDate(List<StockData> marketData) {
        return marketData.isEmpty() ? null : marketData.get(marketData.size() - 1).getDate();
    }
}
