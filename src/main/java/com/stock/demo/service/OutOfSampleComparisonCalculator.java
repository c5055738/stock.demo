package com.stock.demo.service;

import com.stock.demo.model.OutOfSampleComparison;
import com.stock.demo.model.OutOfSampleMetrics;
import com.stock.demo.model.RobustnessGrade;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class OutOfSampleComparisonCalculator {

    public OutOfSampleComparison calculate(OutOfSampleMetrics inSample, OutOfSampleMetrics outOfSample) {
        double returnChange = outOfSample.grossTotalReturn() - inSample.grossTotalReturn();
        double winRateChange = outOfSample.winRate() - inSample.winRate();
        double volatilityChange = outOfSample.volatility() - inSample.volatility();
        double drawdownDeterioration = Math.abs(outOfSample.maxDrawdown()) - Math.abs(inSample.maxDrawdown());

        Double retention = null;
        Double decline = null;
        if (inSample.grossTotalReturn() > 0) {
            retention = round(outOfSample.grossTotalReturn() / inSample.grossTotalReturn() * 100);
            decline = round((inSample.grossTotalReturn() - outOfSample.grossTotalReturn())
                    / Math.abs(inSample.grossTotalReturn()) * 100);
        }

        Assessment assessment = assess(inSample, outOfSample, decline);
        return new OutOfSampleComparison(
                round(returnChange),
                round(winRateChange),
                round(volatilityChange),
                round(drawdownDeterioration),
                retention,
                decline,
                assessment.grade(),
                assessment.reasons()
        );
    }

    private Assessment assess(OutOfSampleMetrics inSample,
                              OutOfSampleMetrics outOfSample,
                              Double decline) {
        if (inSample.numberOfTrades() < 5 || outOfSample.numberOfTrades() < 5) {
            List<String> reasons = new ArrayList<>();
            if (inSample.numberOfTrades() < 5) {
                reasons.add("The In-Sample period contains fewer than five completed trades.");
            }
            if (outOfSample.numberOfTrades() < 5) {
                reasons.add("The Out-of-Sample period contains fewer than five completed trades.");
            }
            return new Assessment(RobustnessGrade.INSUFFICIENT_DATA, reasons);
        }

        if (inSample.grossTotalReturn() <= 0) {
            return new Assessment(
                    RobustnessGrade.INCONCLUSIVE,
                    List.of("In-Sample gross total return was not positive, so deterioration cannot be assessed reliably.")
            );
        }

        if (outOfSample.grossTotalReturn() <= 0) {
            return new Assessment(
                    RobustnessGrade.HIGH,
                    List.of("Out-of-Sample gross total return became negative or zero.")
            );
        }

        if (decline <= 10) {
            return new Assessment(
                    RobustnessGrade.LOW,
                    List.of("Out-of-Sample performance remained within 10% of In-Sample performance.")
            );
        }

        if (decline <= 40) {
            return new Assessment(
                    RobustnessGrade.MODERATE,
                    List.of("Out-of-Sample return declined by more than 10% but no more than 40% relative to In-Sample performance.")
            );
        }

        return new Assessment(
                RobustnessGrade.HIGH,
                List.of("Out-of-Sample return declined by more than 40% relative to In-Sample performance.")
        );
    }

    private double round(double value) {
        return Math.round(value * 100.0) / 100.0;
    }

    private record Assessment(RobustnessGrade grade, List<String> reasons) {
    }
}
