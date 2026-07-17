package com.stock.demo.service;

import com.stock.demo.model.StrategyPerformanceMetrics;
import org.springframework.stereotype.Service;

import java.util.Locale;

@Service
public class ExplanationService {

    public String generateExplanation(String symbol,
                                      int shortPeriod,
                                      int longPeriod,
                                      StrategyPerformanceMetrics metrics) {

        return String.format(
                Locale.US,
                "This result is based on a historical backtest of %s using a moving average strategy. " +
                        "The strategy compares the %d-day moving average with the %d-day moving average. " +
                        "During the historical testing period, the strategy produced %d completed trades. " +
                        "The historical win rate was %.2f%%, meaning that %.2f%% of the completed trades were profitable in the past. " +
                        "However, this does not mean the strategy has the same probability of success in the future. " +
                        "The arithmetic average gross return per completed trade was %.2f%%. " +
                        "The annualised strategy volatility was %.2f%%, based on daily strategy returns, " +
                        "and the maximum drawdown in the strategy equity curve was %.2f%%. " +
                        "Historical performance should be interpreted as decision-support information, not as a prediction or guarantee of future returns.",
                symbol,
                shortPeriod,
                longPeriod,
                metrics.getNumberOfTrades(),
                metrics.getWinRate(),
                metrics.getWinRate(),
                metrics.getAverageReturn(),
                metrics.getVolatility(),
                metrics.getMaxDrawdown()
        );
    }
}
