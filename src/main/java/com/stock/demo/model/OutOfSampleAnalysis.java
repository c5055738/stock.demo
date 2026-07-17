package com.stock.demo.model;

public record OutOfSampleAnalysis(
        boolean available,
        String unavailableReason,
        String evaluationMode,
        String splitMethod,
        double inSampleRatio,
        double outOfSampleRatio,
        int shortPeriod,
        int longPeriod,
        OutOfSamplePeriod inSample,
        OutOfSamplePeriod outOfSample,
        OutOfSampleComparison comparison
) {
    public static final String FIXED_SELECTED_PARAMETERS = "FIXED_SELECTED_PARAMETERS";
    public static final String TRADING_DAY_COUNT = "TRADING_DAY_COUNT";
    public static final String INSUFFICIENT_IN_SAMPLE_MARKET_DAYS = "INSUFFICIENT_IN_SAMPLE_MARKET_DAYS";
    public static final double IN_SAMPLE_RATIO = 0.70;
    public static final double OUT_OF_SAMPLE_RATIO = 0.30;

    public static OutOfSampleAnalysis unavailable(int shortPeriod, int longPeriod, String reason) {
        return new OutOfSampleAnalysis(
                false,
                reason,
                FIXED_SELECTED_PARAMETERS,
                TRADING_DAY_COUNT,
                IN_SAMPLE_RATIO,
                OUT_OF_SAMPLE_RATIO,
                shortPeriod,
                longPeriod,
                null,
                null,
                null
        );
    }
}
