package com.stock.demo.service;

import com.stock.demo.model.BacktestChartData;
import com.stock.demo.model.MarketPricePoint;
import com.stock.demo.model.MetricTimeSeriesPoint;
import com.stock.demo.model.StockData;
import com.stock.demo.model.Trade;
import com.stock.demo.model.TradeSignalPoint;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

@Service
public class BacktestChartDataBuilder {

    public BacktestChartData build(List<StockData> stockDataList,
                                   List<Double> shortMovingAverage,
                                   List<Double> longMovingAverage,
                                   List<Trade> completedTrades) {
        validateAlignedSeries(stockDataList, shortMovingAverage, longMovingAverage);

        Map<LocalDate, IndexedMarketPoint> pointsByDate = new TreeMap<>();
        for (int index = 0; index < stockDataList.size(); index++) {
            StockData stockData = stockDataList.get(index);
            pointsByDate.putIfAbsent(
                    stockData.getDate(),
                    new IndexedMarketPoint(stockData, shortMovingAverage.get(index), longMovingAverage.get(index))
            );
        }

        List<MarketPricePoint> marketPriceSeries = new ArrayList<>();
        List<MetricTimeSeriesPoint> shortMovingAverageSeries = new ArrayList<>();
        List<MetricTimeSeriesPoint> longMovingAverageSeries = new ArrayList<>();

        for (Map.Entry<LocalDate, IndexedMarketPoint> entry : pointsByDate.entrySet()) {
            LocalDate date = entry.getKey();
            IndexedMarketPoint point = entry.getValue();
            StockData stockData = point.stockData();

            marketPriceSeries.add(new MarketPricePoint(
                    date,
                    roundFinite(stockData.getOpen()),
                    roundFinite(stockData.getHigh()),
                    roundFinite(stockData.getLow()),
                    roundFinite(stockData.getClose())
            ));

            if (point.shortMovingAverage() != null) {
                shortMovingAverageSeries.add(
                        new MetricTimeSeriesPoint(date, roundFinite(point.shortMovingAverage()))
                );
            }

            if (point.longMovingAverage() != null) {
                longMovingAverageSeries.add(
                        new MetricTimeSeriesPoint(date, roundFinite(point.longMovingAverage()))
                );
            }
        }

        List<TradeSignalPoint> tradeSignals = buildTradeSignals(completedTrades);
        return new BacktestChartData(
                marketPriceSeries,
                shortMovingAverageSeries,
                longMovingAverageSeries,
                tradeSignals
        );
    }

    private List<TradeSignalPoint> buildTradeSignals(List<Trade> completedTrades) {
        List<TradeSignalPoint> signals = new ArrayList<>();

        for (Trade trade : completedTrades) {
            signals.add(new TradeSignalPoint(
                    trade.getBuyDate(),
                    roundFinite(trade.getBuyPrice()),
                    TradeSignalPoint.SignalType.BUY
            ));
            signals.add(new TradeSignalPoint(
                    trade.getSellDate(),
                    roundFinite(trade.getSellPrice()),
                    TradeSignalPoint.SignalType.SELL
            ));
        }

        return signals.stream()
                .sorted(Comparator.comparing(TradeSignalPoint::date)
                        .thenComparing(TradeSignalPoint::type))
                .toList();
    }

    private void validateAlignedSeries(List<StockData> stockDataList,
                                       List<Double> shortMovingAverage,
                                       List<Double> longMovingAverage) {
        if (stockDataList == null || shortMovingAverage == null || longMovingAverage == null) {
            throw new IllegalArgumentException("Chart data inputs must not be null.");
        }

        if (stockDataList.size() != shortMovingAverage.size()
                || stockDataList.size() != longMovingAverage.size()) {
            throw new IllegalArgumentException("Market prices and moving-average series must be aligned.");
        }
    }

    private double roundFinite(double value) {
        if (!Double.isFinite(value)) {
            throw new IllegalArgumentException("Chart data contains a non-finite numeric value.");
        }

        return Math.round(value * 10_000.0) / 10_000.0;
    }

    private record IndexedMarketPoint(StockData stockData,
                                      Double shortMovingAverage,
                                      Double longMovingAverage) {
    }
}
