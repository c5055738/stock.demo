package com.stock.demo.service;

import com.stock.demo.model.BacktestResult;
import com.stock.demo.model.StockData;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class BacktestingServiceSelectedMarketDataTest {

    private static final LocalDate FIRST_DATE = LocalDate.of(2024, 1, 2);

    private CsvLoader csvLoader;
    private MovingAverageCalculator movingAverageCalculator;
    private RiskAnalysisService riskAnalysisService;
    private ExplanationService explanationService;
    private StrategyPerformanceCalculator strategyPerformanceCalculator;
    private BacktestChartDataBuilder backtestChartDataBuilder;
    private TradeGenerator tradeGenerator;
    private OutOfSampleAnalysisService outOfSampleAnalysisService;
    private CostAnalysisService costAnalysisService;
    private BenchmarkComparisonService benchmarkComparisonService;
    private BacktestingService service;
    private List<StockData> prices;

    @BeforeEach
    void setUp() {
        csvLoader = mock(CsvLoader.class);
        movingAverageCalculator = mock(MovingAverageCalculator.class);
        riskAnalysisService = mock(RiskAnalysisService.class);
        explanationService = mock(ExplanationService.class);
        strategyPerformanceCalculator = mock(StrategyPerformanceCalculator.class);
        backtestChartDataBuilder = mock(BacktestChartDataBuilder.class);
        tradeGenerator = mock(TradeGenerator.class);
        outOfSampleAnalysisService = mock(OutOfSampleAnalysisService.class);
        costAnalysisService = mock(CostAnalysisService.class);
        benchmarkComparisonService = mock(BenchmarkComparisonService.class);
        service = new BacktestingService(
                csvLoader,
                movingAverageCalculator,
                riskAnalysisService,
                explanationService,
                strategyPerformanceCalculator,
                backtestChartDataBuilder,
                tradeGenerator,
                outOfSampleAnalysisService,
                costAnalysisService,
                benchmarkComparisonService
        );
        prices = prices(100, 101, 102, 103, 104);
    }

    @Test
    void uppercasesSymbolAndBuildsCsvFilenameExactlyOnce() {
        when(csvLoader.loadStockData("AAPL.csv")).thenReturn(prices);

        service.loadSelectedMarketData("aapl", null, null);

        verify(csvLoader, times(1)).loadStockData("AAPL.csv");
    }

    @Test
    void doesNotTrimOrOtherwiseNormalizeSymbol() {
        when(csvLoader.loadStockData(" AAPL .csv")).thenReturn(prices);

        service.loadSelectedMarketData(" aapl ", null, null);

        verify(csvLoader).loadStockData(" AAPL .csv");
    }

    @Test
    void nullBoundariesReturnCompleteAvailableRangeInExistingOrder() {
        when(csvLoader.loadStockData("TEST.csv")).thenReturn(prices);

        List<StockData> result = service.loadSelectedMarketData("test", null, null);

        assertEquals(prices, result);
        for (int index = 0; index < prices.size(); index++) {
            assertSame(prices.get(index), result.get(index));
        }
    }

    @Test
    void nullStartUsesFirstDateAndExplicitEndIsInclusive() {
        when(csvLoader.loadStockData("TEST.csv")).thenReturn(prices);

        List<StockData> result = service.loadSelectedMarketData(
                "TEST", null, FIRST_DATE.plusDays(2));

        assertEquals(List.of(prices.get(0), prices.get(1), prices.get(2)), result);
    }

    @Test
    void explicitStartIsInclusiveAndNullEndUsesLastDate() {
        when(csvLoader.loadStockData("TEST.csv")).thenReturn(prices);

        List<StockData> result = service.loadSelectedMarketData(
                "TEST", FIRST_DATE.plusDays(2), null);

        assertEquals(List.of(prices.get(2), prices.get(3), prices.get(4)), result);
    }

    @Test
    void bothBoundariesAreInclusiveAndOutsideRecordsAreExcluded() {
        when(csvLoader.loadStockData("TEST.csv")).thenReturn(prices);

        List<StockData> result = service.loadSelectedMarketData(
                "TEST", FIRST_DATE.plusDays(1), FIRST_DATE.plusDays(3));

        assertEquals(List.of(prices.get(1), prices.get(2), prices.get(3)), result);
    }

    @Test
    void startAfterEndPreservesExceptionTypeAndMessage() {
        when(csvLoader.loadStockData("TEST.csv")).thenReturn(prices);

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> service.loadSelectedMarketData(
                        "TEST", FIRST_DATE.plusDays(2), FIRST_DATE.plusDays(1))
        );

        assertEquals("Start date must be on or before end date.", exception.getMessage());
    }

    @Test
    void startBeforeEarliestPreservesExceptionTypeAndMessage() {
        when(csvLoader.loadStockData("TEST.csv")).thenReturn(prices);

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> service.loadSelectedMarketData("TEST", FIRST_DATE.minusDays(1), null)
        );

        assertEquals("Start date must be within the available CSV date range.", exception.getMessage());
    }

    @Test
    void endAfterLatestPreservesExceptionTypeAndMessage() {
        when(csvLoader.loadStockData("TEST.csv")).thenReturn(prices);

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> service.loadSelectedMarketData("TEST", null, FIRST_DATE.plusDays(5))
        );

        assertEquals("End date must be within the available CSV date range.", exception.getMessage());
    }

    @Test
    void emptyCsvPreservesExceptionTypeAndMessage() {
        when(csvLoader.loadStockData("TEST.csv")).thenReturn(List.of());

        RuntimeException exception = assertThrows(
                RuntimeException.class,
                () -> service.loadSelectedMarketData("TEST", null, null)
        );

        assertEquals("No stock data is available for the selected symbol.", exception.getMessage());
    }

    @Test
    void csvLoaderRuntimeExceptionPropagatesUnchanged() {
        RuntimeException failure = new RuntimeException("CSV_FAILURE");
        when(csvLoader.loadStockData("TEST.csv")).thenThrow(failure);

        assertSame(failure, assertThrows(
                RuntimeException.class,
                () -> service.loadSelectedMarketData("TEST", null, null)
        ));
    }

    @Test
    void shortSelectedRangeIsReturnedWithoutLongPeriodValidation() {
        when(csvLoader.loadStockData("TEST.csv")).thenReturn(prices);

        List<StockData> result = service.loadSelectedMarketData(
                "TEST", FIRST_DATE.plusDays(2), FIRST_DATE.plusDays(2));

        assertEquals(List.of(prices.get(2)), result);
    }

    @Test
    void selectedDataLoadingDoesNotInvokeFinancialServices() {
        when(csvLoader.loadStockData("TEST.csv")).thenReturn(prices);

        service.loadSelectedMarketData("TEST", null, null);

        verifyNoInteractions(
                movingAverageCalculator,
                riskAnalysisService,
                explanationService,
                strategyPerformanceCalculator,
                backtestChartDataBuilder,
                tradeGenerator,
                outOfSampleAnalysisService,
                costAnalysisService,
                benchmarkComparisonService
        );
    }

    @Test
    void repeatedCallsWithIdenticalMockedDataReturnEqualResults() {
        when(csvLoader.loadStockData("TEST.csv")).thenReturn(prices);

        List<StockData> first = service.loadSelectedMarketData(
                "TEST", FIRST_DATE.plusDays(1), FIRST_DATE.plusDays(3));
        List<StockData> second = service.loadSelectedMarketData(
                "TEST", FIRST_DATE.plusDays(1), FIRST_DATE.plusDays(3));

        assertEquals(first, second);
        verify(csvLoader, times(2)).loadStockData("TEST.csv");
    }

    @Test
    void runBacktestStillRejectsRangeShorterThanSelectedLongPeriod() {
        when(csvLoader.loadStockData("TEST.csv")).thenReturn(prices);

        RuntimeException exception = assertThrows(
                RuntimeException.class,
                () -> service.runBacktest(
                        "TEST", 2, 4, FIRST_DATE.plusDays(2), FIRST_DATE.plusDays(4))
        );

        assertEquals(
                "The selected date range is too short for the selected long moving average period.",
                exception.getMessage()
        );
        verify(movingAverageCalculator, never()).calculateMovingAverage(prices, 2);
    }

    @Test
    void runBacktestPreservesInsufficientRangeMessageWhenNullStartFiltersToNoRecords() {
        when(csvLoader.loadStockData("TEST.csv")).thenReturn(prices);

        RuntimeException exception = assertThrows(
                RuntimeException.class,
                () -> service.runBacktest("TEST", 2, 4, null, FIRST_DATE.minusDays(1))
        );

        assertEquals(
                "The selected date range is too short for the selected long moving average period.",
                exception.getMessage()
        );
    }

    @Test
    void runBacktestPreservesInsufficientRangeMessageWhenNullEndFiltersToNoRecords() {
        when(csvLoader.loadStockData("TEST.csv")).thenReturn(prices);

        RuntimeException exception = assertThrows(
                RuntimeException.class,
                () -> service.runBacktest("TEST", 2, 4, FIRST_DATE.plusDays(5), null)
        );

        assertEquals(
                "The selected date range is too short for the selected long moving average period.",
                exception.getMessage()
        );
    }

    @Test
    void validRunBacktestPreservesObservableBehaviorAndUsesSharedLoadingOrder() {
        BacktestingService realService = realService(prices(100, 101, 103, 99, 102, 98));

        BacktestResult result = realService.runBacktest(
                "test", 2, 3, FIRST_DATE, FIRST_DATE.plusDays(5));

        assertEquals("TEST", result.getSymbol());
        assertEquals(2, result.getShortPeriod());
        assertEquals(3, result.getLongPeriod());
        assertEquals(FIRST_DATE, result.getStartDate());
        assertEquals(FIRST_DATE.plusDays(5), result.getEndDate());
        assertEquals(6, result.getMarketPriceSeries().size());
    }

    @Test
    void loadFailureOccursBeforeAnyFinancialDependencyInvocation() {
        when(csvLoader.loadStockData("TEST.csv")).thenThrow(new RuntimeException("LOAD_FAILURE"));

        assertThrows(
                RuntimeException.class,
                () -> service.loadSelectedMarketData("TEST", null, null)
        );

        InOrder order = inOrder(csvLoader, movingAverageCalculator);
        order.verify(csvLoader).loadStockData("TEST.csv");
        verifyNoInteractions(movingAverageCalculator);
    }

    private BacktestingService realService(List<StockData> data) {
        CsvLoader deterministicLoader = new CsvLoader() {
            @Override
            public List<StockData> loadStockData(String filename) {
                return data;
            }
        };
        MovingAverageCalculator maCalculator = new MovingAverageCalculator();
        TradeGenerator generator = new TradeGenerator();
        StrategyPerformanceCalculator performanceCalculator = new StrategyPerformanceCalculator();
        OutOfSampleAnalysisService oosService = new OutOfSampleAnalysisService(
                maCalculator,
                generator,
                performanceCalculator,
                new OutOfSampleComparisonCalculator()
        );
        return new BacktestingService(
                deterministicLoader,
                maCalculator,
                new RiskAnalysisService(),
                new ExplanationService(),
                performanceCalculator,
                new BacktestChartDataBuilder(),
                generator,
                oosService,
                new CostAnalysisService(performanceCalculator),
                new BenchmarkComparisonService(performanceCalculator)
        );
    }

    private List<StockData> prices(double... closes) {
        return java.util.stream.IntStream.range(0, closes.length)
                .mapToObj(index -> new StockData(
                        FIRST_DATE.plusDays(index),
                        closes[index],
                        closes[index],
                        closes[index],
                        closes[index],
                        1_000
                ))
                .toList();
    }
}
