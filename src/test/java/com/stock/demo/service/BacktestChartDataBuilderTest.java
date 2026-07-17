package com.stock.demo.service;

import com.stock.demo.model.BacktestChartData;
import com.stock.demo.model.MarketPricePoint;
import com.stock.demo.model.MetricTimeSeriesPoint;
import com.stock.demo.model.StockData;
import com.stock.demo.model.Trade;
import com.stock.demo.model.TradeSignalPoint;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BacktestChartDataBuilderTest {

    private static final LocalDate START = LocalDate.of(2024, 1, 2);
    private final MovingAverageCalculator movingAverageCalculator = new MovingAverageCalculator();
    private final BacktestChartDataBuilder builder = new BacktestChartDataBuilder();

    @Test
    void buildsKnownSimpleMovingAveragesWithCorrectFirstDatesAndLengths() {
        List<StockData> prices = prices(10, 20, 30, 40, 50);
        List<Double> shortAverage = movingAverageCalculator.calculateMovingAverage(prices, 2);
        List<Double> longAverage = movingAverageCalculator.calculateMovingAverage(prices, 3);

        BacktestChartData chartData = builder.build(prices, shortAverage, longAverage, List.of());

        assertEquals(4, chartData.shortMovingAverageSeries().size());
        assertEquals(3, chartData.longMovingAverageSeries().size());
        assertEquals(START.plusDays(1), chartData.shortMovingAverageSeries().get(0).date());
        assertEquals(START.plusDays(2), chartData.longMovingAverageSeries().get(0).date());
        assertEquals(List.of(15.0, 25.0, 35.0, 45.0), values(chartData.shortMovingAverageSeries()));
        assertEquals(List.of(20.0, 30.0, 40.0), values(chartData.longMovingAverageSeries()));
    }

    @Test
    void marketAndMovingAverageSeriesAreSortedAndMarketDatesAreUnique() {
        List<StockData> prices = List.of(
                stockData(START.plusDays(2), 30),
                stockData(START, 10),
                stockData(START.plusDays(1), 20),
                stockData(START.plusDays(1), 999)
        );
        List<Double> shortAverage = List.of(30.0, 10.0, 20.0, 999.0);
        List<Double> longAverage = List.of(30.0, 10.0, 20.0, 999.0);

        BacktestChartData chartData = builder.build(prices, shortAverage, longAverage, List.of());
        List<LocalDate> marketDates = chartData.marketPriceSeries().stream().map(MarketPricePoint::date).toList();
        List<LocalDate> shortDates = chartData.shortMovingAverageSeries().stream()
                .map(MetricTimeSeriesPoint::date)
                .toList();
        List<LocalDate> longDates = chartData.longMovingAverageSeries().stream()
                .map(MetricTimeSeriesPoint::date)
                .toList();

        assertEquals(List.of(START, START.plusDays(1), START.plusDays(2)), marketDates);
        assertEquals(marketDates, shortDates);
        assertEquals(marketDates, longDates);
        assertEquals(marketDates.size(), new HashSet<>(marketDates).size());
    }

    @Test
    void eachCompletedTradeCreatesMatchingBuyAndSellSignals() {
        List<StockData> prices = prices(100, 110, 90, 95, 105);
        List<Double> averages = Arrays.asList(null, 105.0, 100.0, 92.5, 100.0);
        List<Trade> trades = List.of(
                new Trade(START, START.plusDays(1), 100.123456, 110.654321),
                new Trade(START.plusDays(2), START.plusDays(4), 90.111119, 105.999999)
        );

        BacktestChartData chartData = builder.build(prices, averages, averages, trades);
        List<TradeSignalPoint> signals = chartData.tradeSignals();

        assertEquals(trades.size() * 2, signals.size());
        assertSignal(signals.get(0), trades.get(0).getBuyDate(), 100.1235, TradeSignalPoint.SignalType.BUY);
        assertSignal(signals.get(1), trades.get(0).getSellDate(), 110.6543, TradeSignalPoint.SignalType.SELL);
        assertSignal(signals.get(2), trades.get(1).getBuyDate(), 90.1111, TradeSignalPoint.SignalType.BUY);
        assertSignal(signals.get(3), trades.get(1).getSellDate(), 106.0, TradeSignalPoint.SignalType.SELL);
    }

    @Test
    void zeroCompletedTradesStillReturnMarketAndMovingAverageSeries() {
        List<StockData> prices = prices(10, 20, 30, 40, 50);
        List<Double> shortAverage = movingAverageCalculator.calculateMovingAverage(prices, 2);
        List<Double> longAverage = movingAverageCalculator.calculateMovingAverage(prices, 3);

        BacktestChartData chartData = builder.build(prices, shortAverage, longAverage, List.of());

        assertTrue(chartData.tradeSignals().isEmpty());
        assertEquals(5, chartData.marketPriceSeries().size());
        assertEquals(4, chartData.shortMovingAverageSeries().size());
        assertEquals(3, chartData.longMovingAverageSeries().size());
    }

    @Test
    void allNumericResponseValuesAreFinite() {
        List<StockData> prices = List.of(
                new StockData(START, 10.123456, 11.234567, 9.345678, 10.456789, 1_000),
                new StockData(START.plusDays(1), 11.123456, 12.234567, 10.345678, 11.456789, 1_000),
                new StockData(START.plusDays(2), 12.123456, 13.234567, 11.345678, 12.456789, 1_000)
        );
        List<Double> shortAverage = movingAverageCalculator.calculateMovingAverage(prices, 2);
        List<Double> longAverage = movingAverageCalculator.calculateMovingAverage(prices, 3);
        Trade trade = new Trade(START, START.plusDays(2), prices.get(0).getClose(), prices.get(2).getClose());

        BacktestChartData chartData = builder.build(prices, shortAverage, longAverage, List.of(trade));

        assertTrue(chartData.marketPriceSeries().stream().allMatch(point ->
                Double.isFinite(point.open())
                        && Double.isFinite(point.high())
                        && Double.isFinite(point.low())
                        && Double.isFinite(point.close())));
        assertTrue(chartData.shortMovingAverageSeries().stream().allMatch(point -> Double.isFinite(point.value())));
        assertTrue(chartData.longMovingAverageSeries().stream().allMatch(point -> Double.isFinite(point.value())));
        assertTrue(chartData.tradeSignals().stream().allMatch(point -> Double.isFinite(point.price())));
    }

    private List<StockData> prices(double... closes) {
        List<StockData> prices = new ArrayList<>();
        for (int index = 0; index < closes.length; index++) {
            prices.add(stockData(START.plusDays(index), closes[index]));
        }
        return prices;
    }

    private StockData stockData(LocalDate date, double close) {
        return new StockData(date, close, close + 1, close - 1, close, 1_000);
    }

    private List<Double> values(List<MetricTimeSeriesPoint> points) {
        return points.stream().map(MetricTimeSeriesPoint::value).toList();
    }

    private void assertSignal(TradeSignalPoint signal,
                              LocalDate date,
                              double price,
                              TradeSignalPoint.SignalType type) {
        assertEquals(date, signal.date());
        assertEquals(price, signal.price());
        assertEquals(type, signal.type());
    }
}
