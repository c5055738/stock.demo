package com.stock.demo.service;

import com.stock.demo.model.FrozenParameterOutOfSampleEvaluation;
import com.stock.demo.model.ParameterCandidateEvaluation;
import com.stock.demo.model.ParameterCandidateRankingResult;
import com.stock.demo.model.ParameterOutOfSampleEvaluationResult;
import com.stock.demo.model.RankedParameterCandidate;
import com.stock.demo.model.StockData;
import com.stock.demo.model.StrategyPerformanceMetrics;
import com.stock.demo.model.Trade;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Service
public class TopRankedParameterOutOfSampleEvaluationService {

    public static final String NO_OUT_OF_SAMPLE_MARKET_DAYS = "NO_OUT_OF_SAMPLE_MARKET_DAYS";
    public static final String INSUFFICIENT_IN_SAMPLE_WARM_UP_MARKET_DAYS =
            "INSUFFICIENT_IN_SAMPLE_WARM_UP_MARKET_DAYS";

    private static final int WARM_UP_MARKET_DAY_COUNT = 200;

    private final ParameterAnalysisDataSplitter dataSplitter;
    private final MovingAverageCalculator movingAverageCalculator;
    private final TradeGenerator tradeGenerator;
    private final StrategyPerformanceCalculator strategyPerformanceCalculator;

    public TopRankedParameterOutOfSampleEvaluationService(
            ParameterAnalysisDataSplitter dataSplitter,
            MovingAverageCalculator movingAverageCalculator,
            TradeGenerator tradeGenerator,
            StrategyPerformanceCalculator strategyPerformanceCalculator) {
        this.dataSplitter = dataSplitter;
        this.movingAverageCalculator = movingAverageCalculator;
        this.tradeGenerator = tradeGenerator;
        this.strategyPerformanceCalculator = strategyPerformanceCalculator;
    }

    public ParameterOutOfSampleEvaluationResult evaluate(
            List<StockData> selectedMarketData,
            ParameterCandidateRankingResult rankingResult) {
        if (rankingResult == null) {
            throw new IllegalArgumentException("Parameter candidate ranking result must not be null.");
        }
        if (!rankingResult.available()) {
            return unavailable(rankingResult.unavailableReason());
        }

        ParameterAnalysisDataSplitter.MarketDataSplit split = dataSplitter.split(selectedMarketData);
        if (!split.hasOutOfSampleData()) {
            return unavailable(NO_OUT_OF_SAMPLE_MARKET_DAYS);
        }
        if (!split.hasSufficientInSampleData(WARM_UP_MARKET_DAY_COUNT)) {
            return unavailable(INSUFFICIENT_IN_SAMPLE_WARM_UP_MARKET_DAYS);
        }

        int warmUpStartIndex = split.inSampleData().size() - WARM_UP_MARKET_DAY_COUNT;
        List<StockData> calculationData = List.copyOf(
                split.allMarketData().subList(warmUpStartIndex, split.allMarketData().size())
        );
        List<StockData> evaluationData = split.outOfSampleData();
        LocalDate evaluationStartDate = evaluationData.get(0).getDate();

        List<FrozenParameterOutOfSampleEvaluation> evaluations = new ArrayList<>();
        for (RankedParameterCandidate rankedCandidate : rankingResult.topCandidates()) {
            ParameterCandidateEvaluation inSampleCandidate = rankedCandidate.candidate();
            int shortPeriod = inSampleCandidate.shortPeriod();
            int longPeriod = inSampleCandidate.longPeriod();

            List<Double> shortMovingAverage = movingAverageCalculator.calculateMovingAverage(
                    calculationData,
                    shortPeriod
            );
            List<Double> longMovingAverage = movingAverageCalculator.calculateMovingAverage(
                    calculationData,
                    longPeriod
            );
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
            ParameterCandidateEvaluation outOfSampleCandidate = new ParameterCandidateEvaluation(
                    shortPeriod,
                    longPeriod,
                    metrics.getNumberOfTrades(),
                    metrics.getWinRate(),
                    metrics.getAverageReturn(),
                    metrics.getGrossTotalReturn(),
                    metrics.getVolatility(),
                    metrics.getMaxDrawdown()
            );
            evaluations.add(new FrozenParameterOutOfSampleEvaluation(
                    rankedCandidate.rank(),
                    inSampleCandidate,
                    outOfSampleCandidate
            ));
        }

        return new ParameterOutOfSampleEvaluationResult(
                true,
                null,
                evaluations.size(),
                WARM_UP_MARKET_DAY_COUNT,
                evaluationData.size(),
                evaluationStartDate,
                evaluationData.get(evaluationData.size() - 1).getDate(),
                evaluations
        );
    }

    private ParameterOutOfSampleEvaluationResult unavailable(String reason) {
        return new ParameterOutOfSampleEvaluationResult(
                false,
                reason,
                0,
                0,
                0,
                null,
                null,
                List.of()
        );
    }
}
