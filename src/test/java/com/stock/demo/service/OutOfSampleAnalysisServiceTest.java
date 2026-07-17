package com.stock.demo.service;

import com.stock.demo.model.OutOfSampleAnalysis;
import com.stock.demo.model.OutOfSampleMetrics;
import com.stock.demo.model.StockData;
import com.stock.demo.model.StrategyPerformanceMetrics;
import com.stock.demo.model.Trade;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OutOfSampleAnalysisServiceTest {

    private static final LocalDate START = LocalDate.of(2024, 1, 2);

    @Test
    void tenTradingDaysSplitIntoSevenAndThreeWithoutOverlapOrMissingDates() {
        OutOfSampleAnalysisService service = service(new TradeGenerator(), new StrategyPerformanceCalculator());
        List<StockData> input = irregularPrices(10);
        List<LocalDate> expectedDates = input.stream().map(StockData::getDate).toList();

        OutOfSampleAnalysisService.MarketDaySplit split = service.splitMarketDays(input);
        List<LocalDate> inSampleDates = split.inSample().stream().map(StockData::getDate).toList();
        List<LocalDate> outOfSampleDates = split.outOfSample().stream().map(StockData::getDate).toList();
        List<LocalDate> combinedDates = new ArrayList<>(inSampleDates);
        combinedDates.addAll(outOfSampleDates);

        assertEquals(7, inSampleDates.size());
        assertEquals(3, outOfSampleDates.size());
        assertEquals(expectedDates, combinedDates);
        assertEquals(expectedDates.get(6), inSampleDates.get(6));
        assertEquals(expectedDates.get(7), outOfSampleDates.get(0));
        assertFalse(inSampleDates.stream().anyMatch(outOfSampleDates::contains));
    }

    @Test
    void splitUsesFloorAndTradingRecordsRatherThanCalendarDuration() {
        OutOfSampleAnalysisService service = service(new TradeGenerator(), new StrategyPerformanceCalculator());
        OutOfSampleAnalysisService.MarketDaySplit split = service.splitMarketDays(irregularPrices(11));

        assertEquals(7, split.inSample().size());
        assertEquals(4, split.outOfSample().size());
        assertEquals(START.plusDays(20), split.inSample().get(6).getDate());
        assertEquals(START.plusDays(35), split.outOfSample().get(0).getDate());
    }

    @Test
    void exactSeventyPercentIsNotReducedByFloatingPointPrecision() {
        OutOfSampleAnalysisService service = service(new TradeGenerator(), new StrategyPerformanceCalculator());
        List<StockData> prices = java.util.stream.IntStream.range(0, 90)
                .mapToObj(index -> new StockData(
                        START.plusDays(index * 2L),
                        100 + index,
                        100 + index,
                        100 + index,
                        100 + index,
                        1_000
                ))
                .toList();

        OutOfSampleAnalysisService.MarketDaySplit split = service.splitMarketDays(prices);

        assertEquals(63, split.inSample().size());
        assertEquals(27, split.outOfSample().size());
    }

    @Test
    void splitSortsDatesAndRemovesDuplicateMarketDates() {
        OutOfSampleAnalysisService service = service(new TradeGenerator(), new StrategyPerformanceCalculator());
        List<StockData> shuffled = new ArrayList<>(irregularPrices(10));
        shuffled.add(shuffled.get(3));
        Collections.reverse(shuffled);

        OutOfSampleAnalysisService.MarketDaySplit split = service.splitMarketDays(shuffled);
        List<LocalDate> dates = split.allMarketDays().stream().map(StockData::getDate).toList();

        assertEquals(10, dates.size());
        assertEquals(dates.stream().distinct().toList(), dates);
        assertEquals(dates.stream().sorted().toList(), dates);
    }

    @Test
    void fixedParametersWarmUpAndCanonicalMetricsRespectPeriodBoundaries() {
        RecordingTradeGenerator tradeGenerator = new RecordingTradeGenerator();
        RecordingPerformanceCalculator performanceCalculator = new RecordingPerformanceCalculator();
        OutOfSampleAnalysisService service = service(tradeGenerator, performanceCalculator);

        OutOfSampleAnalysis analysis = service.analyse(irregularPrices(10), 2, 3);

        assertTrue(analysis.available());
        assertNull(analysis.unavailableReason());
        assertEquals("FIXED_SELECTED_PARAMETERS", analysis.evaluationMode());
        assertEquals("TRADING_DAY_COUNT", analysis.splitMethod());
        assertEquals(2, analysis.shortPeriod());
        assertEquals(3, analysis.longPeriod());
        assertEquals(7, analysis.inSample().marketDayCount());
        assertEquals(3, analysis.outOfSample().marketDayCount());

        assertEquals(List.of(7, 3), performanceCalculator.marketDataSizes);
        assertEquals(2, tradeGenerator.calls.size());
        RecordedTradeCall oosCall = tradeGenerator.calls.get(1);
        assertEquals(5, oosCall.marketData().size());
        assertEquals(analysis.outOfSample().startDate(), oosCall.firstEvaluationDate());
        assertEquals(2, oosCall.marketData().stream()
                .filter(data -> data.getDate().isBefore(oosCall.firstEvaluationDate()))
                .count());
        assertTrue(oosCall.marketData().stream()
                .filter(data -> data.getDate().isBefore(oosCall.firstEvaluationDate()))
                .allMatch(data -> data.getDate().isBefore(analysis.outOfSample().startDate())));
        assertFinite(analysis.inSample().metrics());
        assertFinite(analysis.outOfSample().metrics());
    }

    @Test
    void zeroTradePeriodsRemainFiniteAndSafe() {
        OutOfSampleAnalysis analysis = service(new TradeGenerator(), new StrategyPerformanceCalculator())
                .analyse(irregularPrices(10), 2, 3);

        assertEquals(0, analysis.inSample().metrics().numberOfTrades());
        assertEquals(0, analysis.outOfSample().metrics().numberOfTrades());
        assertFinite(analysis.inSample().metrics());
        assertFinite(analysis.outOfSample().metrics());
    }

    @Test
    void insufficientInSampleMarketDaysReturnsUnavailableAnalysis() {
        OutOfSampleAnalysis analysis = service(new TradeGenerator(), new StrategyPerformanceCalculator())
                .analyse(irregularPrices(6), 2, 5);

        assertFalse(analysis.available());
        assertEquals("INSUFFICIENT_IN_SAMPLE_MARKET_DAYS", analysis.unavailableReason());
        assertNull(analysis.inSample());
        assertNull(analysis.outOfSample());
        assertNull(analysis.comparison());
    }

    private OutOfSampleAnalysisService service(TradeGenerator tradeGenerator,
                                               StrategyPerformanceCalculator performanceCalculator) {
        return new OutOfSampleAnalysisService(
                new MovingAverageCalculator(),
                tradeGenerator,
                performanceCalculator,
                new OutOfSampleComparisonCalculator()
        );
    }

    private void assertFinite(OutOfSampleMetrics metrics) {
        assertTrue(Double.isFinite(metrics.winRate()));
        assertTrue(Double.isFinite(metrics.averageReturn()));
        assertTrue(Double.isFinite(metrics.grossTotalReturn()));
        assertTrue(Double.isFinite(metrics.volatility()));
        assertTrue(Double.isFinite(metrics.maxDrawdown()));
    }

    private List<StockData> irregularPrices(int count) {
        int[] dayOffsets = {0, 1, 6, 10, 11, 18, 20, 35, 36, 50, 65, 66};
        return java.util.stream.IntStream.range(0, count)
                .mapToObj(index -> {
                    double close = 100 + index;
                    return new StockData(
                            START.plusDays(dayOffsets[index]),
                            close,
                            close,
                            close,
                            close,
                            1_000
                    );
                })
                .toList();
    }

    private static class RecordingTradeGenerator extends TradeGenerator {
        private final List<RecordedTradeCall> calls = new ArrayList<>();

        @Override
        public List<Trade> generate(List<StockData> stockData,
                                    List<Double> shortMovingAverage,
                                    List<Double> longMovingAverage,
                                    LocalDate firstEvaluationDate) {
            calls.add(new RecordedTradeCall(List.copyOf(stockData), firstEvaluationDate));
            return super.generate(stockData, shortMovingAverage, longMovingAverage, firstEvaluationDate);
        }
    }

    private static class RecordingPerformanceCalculator extends StrategyPerformanceCalculator {
        private final List<Integer> marketDataSizes = new ArrayList<>();

        @Override
        public StrategyPerformanceMetrics calculate(List<StockData> stockDataList, List<Trade> completedTrades) {
            marketDataSizes.add(stockDataList.size());
            return super.calculate(stockDataList, completedTrades);
        }
    }

    private record RecordedTradeCall(List<StockData> marketData, LocalDate firstEvaluationDate) {
    }
}
