package com.stock.demo.service;

import com.stock.demo.model.OutOfSampleComparison;
import com.stock.demo.model.OutOfSampleMetrics;
import com.stock.demo.model.RobustnessGrade;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OutOfSampleComparisonCalculatorTest {

    private final OutOfSampleComparisonCalculator calculator = new OutOfSampleComparisonCalculator();

    @Test
    void comparisonFormulasAndNegativeOutOfSampleReturnAreCalculatedExactly() {
        OutOfSampleComparison result = calculator.calculate(
                metrics(10, 40.0, 1.25, 10.50, 22.40, -18.30),
                metrics(8, 25.0, -2.10, -8.40, 31.20, -24.80)
        );

        assertEquals(-18.90, result.grossTotalReturnChangePercentagePoints());
        assertEquals(-15.00, result.winRateChangePercentagePoints());
        assertEquals(8.80, result.volatilityChangePercentagePoints());
        assertEquals(6.50, result.maxDrawdownDeteriorationPercentagePoints());
        assertEquals(-80.00, result.performanceRetentionPercentage());
        assertEquals(180.00, result.oosReturnDeclinePercentage());
        assertEquals(RobustnessGrade.HIGH, result.robustnessGrade());
    }

    @Test
    void nonPositiveInSampleReturnMakesRetentionAndDeclineNullAndGradeInconclusive() {
        OutOfSampleComparison result = calculator.calculate(
                metrics(5, 40, 0, 0, 10, -5),
                metrics(5, 40, 0, 5, 10, -5)
        );

        assertNull(result.performanceRetentionPercentage());
        assertNull(result.oosReturnDeclinePercentage());
        assertEquals(RobustnessGrade.INCONCLUSIVE, result.robustnessGrade());
    }

    @Test
    void lowGradeAppliesWhenDeclineIsAtMostTenPercent() {
        OutOfSampleComparison result = calculator.calculate(
                metrics(5, 50, 1, 100, 10, -5),
                metrics(5, 50, 1, 90, 10, -5)
        );

        assertEquals(10.0, result.oosReturnDeclinePercentage());
        assertEquals(RobustnessGrade.LOW, result.robustnessGrade());
    }

    @Test
    void moderateGradeAppliesWhenDeclineIsBetweenTenAndFortyPercent() {
        OutOfSampleComparison result = calculator.calculate(
                metrics(5, 50, 1, 100, 10, -5),
                metrics(5, 50, 1, 70, 10, -5)
        );

        assertEquals(30.0, result.oosReturnDeclinePercentage());
        assertEquals(RobustnessGrade.MODERATE, result.robustnessGrade());
    }

    @Test
    void highGradeAppliesWhenDeclineExceedsFortyPercent() {
        OutOfSampleComparison result = calculator.calculate(
                metrics(5, 50, 1, 100, 10, -5),
                metrics(5, 50, 1, 59, 10, -5)
        );

        assertEquals(RobustnessGrade.HIGH, result.robustnessGrade());
        assertTrue(result.reasons().get(0).contains("more than 40%"));
    }

    @Test
    void fewerThanFiveCompletedTradesTakesPrecedenceOverOtherGrades() {
        OutOfSampleComparison result = calculator.calculate(
                metrics(10, 50, 1, 100, 10, -5),
                metrics(4, 50, 1, -20, 10, -5)
        );

        assertEquals(RobustnessGrade.INSUFFICIENT_DATA, result.robustnessGrade());
        assertTrue(result.reasons().get(0).contains("fewer than five"));
    }

    private OutOfSampleMetrics metrics(int trades,
                                       double winRate,
                                       double averageReturn,
                                       double grossReturn,
                                       double volatility,
                                       double maxDrawdown) {
        return new OutOfSampleMetrics(trades, winRate, averageReturn, grossReturn, volatility, maxDrawdown);
    }
}
