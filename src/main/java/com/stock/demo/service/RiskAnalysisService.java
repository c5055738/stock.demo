package com.stock.demo.service;

import com.stock.demo.model.StrategyPerformanceMetrics;
import org.springframework.stereotype.Service;

@Service
public class RiskAnalysisService {

    // Decision-support threshold for this application, not a universal investment rule.
    static final double HIGH_ANNUALISED_STRATEGY_VOLATILITY_THRESHOLD = 30.0;

    public String generateBehaviouralWarning(StrategyPerformanceMetrics metrics) {
        StringBuilder warning = new StringBuilder();

        if (metrics.getNumberOfTrades() == 0) {
            warning.append("No completed trades were generated during this historical period. ");
            warning.append("The strategy may not provide enough evidence for meaningful interpretation. ");
            return warning.toString();
        }

        if (metrics.getWinRate() >= 60 && metrics.getMaxDrawdown() <= -20) {
            warning.append("Although the historical win rate appears positive, the strategy also experienced a large drawdown. ");
            warning.append("Investors should avoid overconfidence and should not interpret win rate as a guarantee of safety. ");
        }

        if (metrics.getAverageReturn() > 0
                && metrics.getVolatility() > HIGH_ANNUALISED_STRATEGY_VOLATILITY_THRESHOLD) {
            warning.append("The strategy produced positive average returns, but the annualised strategy volatility was relatively high. ");
            warning.append("This means the investment experience may still involve unstable equity movements. ");
        }

        if (metrics.getMaxDrawdown() <= -20) {
            warning.append("The maximum drawdown in the strategy equity curve was significant. ");
            warning.append("This may trigger loss aversion, where investors feel strong emotional pressure during losses. ");
        }

        if (metrics.getWinRate() < 50) {
            warning.append("The historical win rate was below 50%. ");
            warning.append("Users should be cautious when interpreting this strategy as reliable. ");
        }

        if (warning.isEmpty()) {
            warning.append("The result should still be interpreted carefully. ");
            warning.append("Historical data can support understanding, but it cannot remove market uncertainty. ");
        }

        return warning.toString();
    }
}
