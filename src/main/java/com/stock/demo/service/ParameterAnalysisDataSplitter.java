package com.stock.demo.service;

import com.stock.demo.model.StockData;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

@Service
public class ParameterAnalysisDataSplitter {

    private static final int IN_SAMPLE_PERCENT = 70;

    public MarketDataSplit split(List<StockData> selectedMarketData) {
        List<StockData> marketData = selectedMarketData == null ? List.of() : selectedMarketData;
        Map<LocalDate, StockData> recordsByDate = new TreeMap<>();

        for (StockData record : marketData) {
            if (record == null || record.getDate() == null) {
                throw new IllegalArgumentException("Market records and market dates must not be null.");
            }
            recordsByDate.putIfAbsent(record.getDate(), record);
        }

        List<StockData> sortedUniqueMarketData = List.copyOf(new ArrayList<>(recordsByDate.values()));
        int splitIndex = (int) ((long) sortedUniqueMarketData.size() * IN_SAMPLE_PERCENT / 100);

        return new MarketDataSplit(
                sortedUniqueMarketData,
                sortedUniqueMarketData.subList(0, splitIndex),
                sortedUniqueMarketData.subList(splitIndex, sortedUniqueMarketData.size())
        );
    }

    public record MarketDataSplit(List<StockData> allMarketData,
                                  List<StockData> inSampleData,
                                  List<StockData> outOfSampleData) {

        public MarketDataSplit {
            allMarketData = List.copyOf(allMarketData);
            inSampleData = List.copyOf(inSampleData);
            outOfSampleData = List.copyOf(outOfSampleData);
        }

        public boolean hasSufficientInSampleData(int requiredMarketDays) {
            return inSampleData.size() >= requiredMarketDays;
        }

        public boolean hasOutOfSampleData() {
            return !outOfSampleData.isEmpty();
        }
    }
}
