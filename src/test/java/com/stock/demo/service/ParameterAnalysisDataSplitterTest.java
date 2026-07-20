package com.stock.demo.service;

import com.stock.demo.model.StockData;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ParameterAnalysisDataSplitterTest {

    private static final LocalDate START = LocalDate.of(2020, 1, 2);
    private final ParameterAnalysisDataSplitter splitter = new ParameterAnalysisDataSplitter();

    @Test
    void sortsShuffledMarketDates() {
        List<StockData> input = new ArrayList<>(prices(10));
        Collections.shuffle(input, new java.util.Random(7));

        List<LocalDate> dates = dates(splitter.split(input).allMarketData());

        assertEquals(dates.stream().sorted().toList(), dates);
    }

    @Test
    void deduplicatesDuplicateDates() {
        List<StockData> input = new ArrayList<>(prices(10));
        input.add(input.get(4));
        input.add(input.get(4));

        List<StockData> actual = splitter.split(input).allMarketData();

        assertEquals(10, actual.size());
        assertEquals(10, new HashSet<>(dates(actual)).size());
    }

    @Test
    void usesFloorForSeventyThirtySplit() {
        ParameterAnalysisDataSplitter.MarketDataSplit split = splitter.split(prices(12));

        assertEquals(8, split.inSampleData().size());
        assertEquals(4, split.outOfSampleData().size());
    }

    @Test
    void tenRecordsSplitIntoSevenInSampleAndThreeOutOfSample() {
        ParameterAnalysisDataSplitter.MarketDataSplit split = splitter.split(prices(10));

        assertEquals(7, split.inSampleData().size());
        assertEquals(3, split.outOfSampleData().size());
    }

    @Test
    void elevenRecordsSplitIntoSevenInSampleAndFourOutOfSample() {
        ParameterAnalysisDataSplitter.MarketDataSplit split = splitter.split(prices(11));

        assertEquals(7, split.inSampleData().size());
        assertEquals(4, split.outOfSampleData().size());
    }

    @Test
    void inSampleAndOutOfSampleDatesDoNotOverlap() {
        ParameterAnalysisDataSplitter.MarketDataSplit split = splitter.split(prices(20));
        HashSet<LocalDate> inSampleDates = new HashSet<>(dates(split.inSampleData()));

        assertTrue(dates(split.outOfSampleData()).stream().noneMatch(inSampleDates::contains));
    }

    @Test
    void splitDoesNotLoseMarketRecords() {
        ParameterAnalysisDataSplitter.MarketDataSplit split = splitter.split(prices(23));
        List<StockData> combined = new ArrayList<>(split.inSampleData());
        combined.addAll(split.outOfSampleData());

        assertEquals(split.allMarketData(), combined);
    }

    @Test
    void bothPeriodsRemainChronological() {
        ParameterAnalysisDataSplitter.MarketDataSplit split = splitter.split(prices(20));

        assertEquals(dates(split.inSampleData()).stream().sorted().toList(), dates(split.inSampleData()));
        assertEquals(dates(split.outOfSampleData()).stream().sorted().toList(), dates(split.outOfSampleData()));
        assertTrue(split.inSampleData().get(split.inSampleData().size() - 1).getDate()
                .isBefore(split.outOfSampleData().get(0).getDate()));
    }

    @Test
    void nullInputIsHandledAsAnEmptyImmutableSplit() {
        ParameterAnalysisDataSplitter.MarketDataSplit split = splitter.split(null);

        assertTrue(split.allMarketData().isEmpty());
        assertTrue(split.inSampleData().isEmpty());
        assertTrue(split.outOfSampleData().isEmpty());
        assertFalse(split.hasOutOfSampleData());
    }

    @Test
    void detectsInsufficientInSampleMarketDays() {
        ParameterAnalysisDataSplitter.MarketDataSplit split = splitter.split(prices(286));

        assertEquals(200, split.inSampleData().size());
        assertFalse(split.hasSufficientInSampleData(201));
    }

    @Test
    void detectsEmptyOutOfSamplePeriod() {
        ParameterAnalysisDataSplitter.MarketDataSplit split = splitter.split(List.of());

        assertFalse(split.hasOutOfSampleData());
    }

    private List<StockData> prices(int count) {
        return java.util.stream.IntStream.range(0, count)
                .mapToObj(index -> stockData(START.plusDays(index * 2L), 100 + index))
                .toList();
    }

    private StockData stockData(LocalDate date, double close) {
        return new StockData(date, close, close, close, close, 1_000);
    }

    private List<LocalDate> dates(List<StockData> marketData) {
        return marketData.stream().map(StockData::getDate).toList();
    }
}
