package com.stock.demo.service;

import com.stock.demo.model.StockData;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class MovingAverageCalculator {

    public List<Double> calculateMovingAverage(List<StockData> stockDataList, int period) {
        if (period <= 0) {
            throw new IllegalArgumentException("Moving average period must be greater than 0.");
        }

        List<Double> movingAverages = new ArrayList<>();
        double rollingSum = 0;

        for (int i = 0; i < stockDataList.size(); i++) {
            rollingSum += stockDataList.get(i).getClose();

            if (i >= period) {
                rollingSum -= stockDataList.get(i - period).getClose();
            }

            if (i >= period - 1) {
                movingAverages.add(rollingSum / period);
            } else {
                movingAverages.add(null);
            }
        }

        return movingAverages;
    }
}