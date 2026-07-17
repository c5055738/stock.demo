package com.stock.demo.model;

import java.util.List;

public record OutOfSampleComparison(
        double grossTotalReturnChangePercentagePoints,
        double winRateChangePercentagePoints,
        double volatilityChangePercentagePoints,
        double maxDrawdownDeteriorationPercentagePoints,
        Double performanceRetentionPercentage,
        Double oosReturnDeclinePercentage,
        RobustnessGrade robustnessGrade,
        List<String> reasons
) {
    public OutOfSampleComparison {
        reasons = List.copyOf(reasons);
    }
}
