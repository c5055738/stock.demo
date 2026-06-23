package com.stock.demo.service;

import org.springframework.stereotype.Service;

import java.util.Locale;

@Service
public class ExplanationService {

    public String generateExplanation(String symbol,
                                      int shortPeriod,
                                      int longPeriod,
                                      double winRate,
                                      double averageReturn,
                                      double volatility,
                                      double maxDrawdown,
                                      int numberOfTrades) {

        return String.format(
                Locale.US,
                "This result is based on a historical backtest of %s using a moving average strategy. " +
                        "The strategy compares the %d-day moving average with the %d-day moving average. " +
                        "During the historical testing period, the strategy produced %d completed trades. " +
                        "The historical win rate was %.2f%%, meaning that %.2f%% of the completed trades were profitable in the past. " +
                        "However, this does not mean the strategy has the same probability of success in the future. " +
                        "The average return per trade was %.2f%%. The historical daily volatility was %.2f%%, and the maximum drawdown was %.2f%%. " +
                        "Historical performance should be interpreted as decision-support information, not as a prediction or guarantee of future returns.",
                symbol,
                shortPeriod,
                longPeriod,
                numberOfTrades,
                winRate,
                winRate,
                averageReturn,
                volatility,
                maxDrawdown
        );
    }

    public String generateBehaviouralWarning(double winRate,
                                             double averageReturn,
                                             double volatility,
                                             double maxDrawdown,
                                             int numberOfTrades) {

        StringBuilder warning = new StringBuilder();

        if (numberOfTrades == 0) {
            warning.append("No completed trades were generated during this historical period. ");
            warning.append("The strategy may not provide enough evidence for meaningful interpretation. ");
            return warning.toString();
        }

        if (winRate >= 60 && maxDrawdown <= -20) {
            warning.append("Although the historical win rate appears positive, the strategy also experienced a large drawdown. ");
            warning.append("Investors should avoid overconfidence and should not interpret win rate as a guarantee of safety. ");
        }

        if (averageReturn > 0 && volatility > 2) {
            warning.append("The strategy produced positive average returns, but the volatility was relatively high. ");
            warning.append("This means the investment experience may still involve unstable price movements. ");
        }

        if (maxDrawdown <= -20) {
            warning.append("The maximum drawdown was significant. ");
            warning.append("This may trigger loss aversion, where investors feel strong emotional pressure during losses. ");
        }

        if (winRate < 50) {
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