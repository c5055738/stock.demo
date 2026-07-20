package com.stock.demo.model;

public record ParameterCandidateEvaluation(
        int shortPeriod,
        int longPeriod,
        int numberOfTrades,
        double winRate,
        double averageReturn,
        double grossTotalReturn,
        double volatility,
        double maxDrawdown
) {

    public static final int MIN_SHORT_PERIOD = 5;
    public static final int MAX_SHORT_PERIOD = 50;
    public static final int MIN_LONG_PERIOD = 20;
    public static final int MAX_LONG_PERIOD = 200;

    public ParameterCandidateEvaluation {
        if (shortPeriod < MIN_SHORT_PERIOD || shortPeriod > MAX_SHORT_PERIOD) {
            throw new IllegalArgumentException("Short period must be between 5 and 50.");
        }
        if (longPeriod < MIN_LONG_PERIOD || longPeriod > MAX_LONG_PERIOD) {
            throw new IllegalArgumentException("Long period must be between 20 and 200.");
        }
        if (shortPeriod >= longPeriod) {
            throw new IllegalArgumentException("Short period must be less than long period.");
        }
        if (numberOfTrades < 0) {
            throw new IllegalArgumentException("Number of trades must not be negative.");
        }
        if (!Double.isFinite(winRate)
                || !Double.isFinite(averageReturn)
                || !Double.isFinite(grossTotalReturn)
                || !Double.isFinite(volatility)
                || !Double.isFinite(maxDrawdown)) {
            throw new IllegalArgumentException("Candidate metric values must be finite.");
        }
    }
}
