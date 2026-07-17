package com.stock.demo.service;

import com.stock.demo.model.StockData;
import com.stock.demo.model.Trade;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Service
public class TradeGenerator {

    public List<Trade> generate(List<StockData> stockData,
                                List<Double> shortMovingAverage,
                                List<Double> longMovingAverage) {
        LocalDate firstEvaluationDate = stockData.isEmpty() ? null : stockData.get(0).getDate();
        return generate(stockData, shortMovingAverage, longMovingAverage, firstEvaluationDate);
    }

    public List<Trade> generate(List<StockData> stockData,
                                List<Double> shortMovingAverage,
                                List<Double> longMovingAverage,
                                LocalDate firstEvaluationDate) {
        if (stockData.size() != shortMovingAverage.size() || stockData.size() != longMovingAverage.size()) {
            throw new IllegalArgumentException("Price and moving-average series must have equal lengths.");
        }

        List<Trade> trades = new ArrayList<>();
        boolean holding = false;
        StockData buyData = null;

        for (int index = 1; index < stockData.size(); index++) {
            StockData currentData = stockData.get(index);
            if (firstEvaluationDate != null && currentData.getDate().isBefore(firstEvaluationDate)) {
                continue;
            }

            Double previousShort = shortMovingAverage.get(index - 1);
            Double previousLong = longMovingAverage.get(index - 1);
            Double currentShort = shortMovingAverage.get(index);
            Double currentLong = longMovingAverage.get(index);

            if (previousShort == null || previousLong == null || currentShort == null || currentLong == null) {
                continue;
            }

            boolean buySignal = previousShort <= previousLong && currentShort > currentLong;
            boolean sellSignal = previousShort >= previousLong && currentShort < currentLong;

            if (!holding && buySignal) {
                holding = true;
                buyData = currentData;
            } else if (holding && sellSignal) {
                if (buyData != null && currentData.getDate().isAfter(buyData.getDate())) {
                    trades.add(new Trade(
                            buyData.getDate(),
                            currentData.getDate(),
                            buyData.getClose(),
                            currentData.getClose()
                    ));
                }
                holding = false;
                buyData = null;
            }
        }

        return List.copyOf(trades);
    }
}
