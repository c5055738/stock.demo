package com.stock.demo.model;

import java.util.List;

public record BacktestChartData(List<MarketPricePoint> marketPriceSeries,
                                List<MetricTimeSeriesPoint> shortMovingAverageSeries,
                                List<MetricTimeSeriesPoint> longMovingAverageSeries,
                                List<TradeSignalPoint> tradeSignals) {

    public BacktestChartData {
        marketPriceSeries = List.copyOf(marketPriceSeries);
        shortMovingAverageSeries = List.copyOf(shortMovingAverageSeries);
        longMovingAverageSeries = List.copyOf(longMovingAverageSeries);
        tradeSignals = List.copyOf(tradeSignals);
    }
}
