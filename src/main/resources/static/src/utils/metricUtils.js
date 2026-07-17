export function calculateStandardDeviation(values) {
  if (values.length === 0) {
    return 0;
  }

  const average = values.reduce((sum, value) => sum + value, 0) / values.length;
  const variance = values.reduce((sum, value) => sum + (value - average) ** 2, 0) / values.length;
  return Math.sqrt(variance);
}

export function getTradeDate(trade) {
  return trade.sellDate ?? trade.exitDate ?? trade.buyDate ?? trade.entryDate ?? "";
}

export function getTradeReturn(trade) {
  return trade.returnPercentage ?? trade.returnPercent ?? 0;
}

export function groupTradesByMonth(trades) {
  const buckets = new Map();

  trades.forEach((trade) => {
    const date = getTradeDate(trade);
    const label = date
      ? new Date(`${date}T00:00:00`).toLocaleString("en-US", { month: "short", year: "2-digit" })
      : "N/A";
    buckets.set(label, (buckets.get(label) ?? 0) + 1);
  });

  return {
    labels: Array.from(buckets.keys()),
    data: Array.from(buckets.values()),
  };
}

export function getRollingVolatilitySeries(trades, windowSize = 4) {
  return trades.map((trade, index) => {
    const windowReturns = trades.slice(Math.max(0, index - windowSize + 1), index + 1).map(getTradeReturn);
    return {
      label: getTradeDate(trade) || `Trade ${index + 1}`,
      value: Number(calculateStandardDeviation(windowReturns).toFixed(2)),
    };
  });
}

export function getDrawdownSeries(trades) {
  let equity = 100;
  let runningPeak = 100;

  return trades.map((trade, index) => {
    equity *= 1 + getTradeReturn(trade) / 100;
    runningPeak = Math.max(runningPeak, equity);

    return {
      label: getTradeDate(trade) || `Trade ${index + 1}`,
      value: Number((((equity - runningPeak) / runningPeak) * 100).toFixed(2)),
    };
  });
}

export function getAverageReturnByPeriod(trades) {
  const latestDate = trades.length > 0 ? new Date(`${getTradeDate(trades[trades.length - 1])}T00:00:00`) : new Date();
  const periods = [
    ["1M", 1],
    ["3M", 3],
    ["6M", 6],
    ["1Y", 12],
    ["All Time", null],
  ];

  return periods.map(([label, months]) => {
    const periodTrades =
      months === null
        ? trades
        : trades.filter((trade) => {
            const startDate = new Date(latestDate);
            startDate.setMonth(startDate.getMonth() - months);
            return new Date(`${getTradeDate(trade)}T00:00:00`) >= startDate;
          });
    const average =
      periodTrades.length > 0
        ? periodTrades.reduce((sum, trade) => sum + getTradeReturn(trade), 0) / periodTrades.length
        : 0;

    return Number(average.toFixed(2));
  });
}

export function getTradeMetrics(backtestData) {
  const trades = backtestData?.trades ?? backtestData?.tradeHistory ?? [];
  const returns = trades.map(getTradeReturn);
  const wins = returns.filter((value) => value > 0).length;
  const losses = Math.max(0, trades.length - wins);
  const winRate = trades.length > 0 ? (wins / trades.length) * 100 : 0;
  const averageReturn = returns.length > 0 ? returns.reduce((sum, value) => sum + value, 0) / returns.length : 0;
  const drawdownSeries = getDrawdownSeries(trades);
  const maxDrawdown = drawdownSeries.length > 0 ? Math.min(...drawdownSeries.map((point) => point.value)) : 0;
  const volatilitySeries = getRollingVolatilitySeries(trades);
  const volatility =
    volatilitySeries.length > 0 ? volatilitySeries[volatilitySeries.length - 1].value : backtestData?.volatility ?? 0;

  return { trades, wins, losses, winRate, averageReturn, volatility, maxDrawdown };
}

export function getSampleSizeInterpretation(completedTrades) {
  if (completedTrades === 0) {
    return {
      label: "No completed trades",
      tone: "none",
      explanation:
        "No completed trades were generated during the selected backtest period, so a win rate and other trade-based metrics cannot be calculated. This can happen when the selected date range is too short or when the moving average signals did not complete a full buy-sell cycle within the selected window. Historical results cannot be interpreted from zero completed trades. Consider using a longer time period or adjusting parameters to capture more complete signal cycles.",
      warnings: [
        ["Insufficient evidence:", "No completed trades means the strategy outcome cannot yet be evaluated."],
        ["Premature judgment:", "Avoid concluding that the strategy is good or bad from an empty result."],
        ["Data-range limitation:", "A narrow date range may fail to capture a full signal cycle."],
        ["Need for broader context:", "You may need a longer period or different parameter settings before interpreting performance."],
      ],
    };
  }

  if (completedTrades <= 5) {
    return {
      label: "Very small sample",
      tone: "very-small",
      explanation:
        "Because this result is drawn from very few completed trades, it should be interpreted with caution. A small change in trade outcomes could significantly change the win rate. Historical results do not guarantee future performance.",
      warnings: [
        ["Overconfidence bias:", "A high win rate based on only a few trades may create a false sense of reliability."],
        ["Small sample bias:", "The result may not represent the strategy's longer-term behaviour."],
        ["Recency bias:", "Recent winning trades may be overemphasised."],
        ["Confirmation bias:", "Users may focus on the high win rate while ignoring uncertainty and risk."],
      ],
    };
  }

  if (completedTrades <= 15) {
    return {
      label: "Small sample",
      tone: "small",
      explanation:
        "This result is based on a limited number of completed trades, so it provides some insight but may still be unstable. More trades would be needed to judge the strategy more confidently. Historical results do not guarantee future performance.",
      warnings: [
        ["Overconfidence risk:", "A reasonable win rate may still be misleading with limited trade history."],
        ["Anchoring bias:", "Users may anchor on the percentage and ignore sample size."],
        ["Outcome bias:", "A few recent wins may lead users to overestimate strategy quality."],
        ["Neglect of downside risk:", "Win rate alone does not capture drawdown or loss size."],
      ],
    };
  }

  if (completedTrades <= 30) {
    return {
      label: "Moderate sample",
      tone: "moderate",
      explanation:
        "This sample is more informative and offers a clearer view of the strategy's historical behaviour. However, it still reflects only past market conditions and should not be treated as a prediction. Historical results do not guarantee future performance.",
      warnings: [
        ["Representativeness bias:", "Users may assume the past sample fully represents future market behaviour."],
        ["Overgeneralisation:", "A moderate historical edge does not guarantee persistence."],
        ["Hindsight bias:", "After seeing the result, users may believe the outcome was more predictable than it really was."],
        ["Underestimation of uncertainty:", "Even a moderate sample still contains noise and regime-specific effects."],
      ],
    };
  }

  return {
    label: "Larger sample",
    tone: "larger",
    explanation:
      "This estimate is based on a larger number of completed trades and therefore provides a more stable historical indication of strategy performance. However, it remains a historical measure and should not be interpreted as a guarantee of future results.",
    warnings: [
      ["False certainty:", "A larger sample can feel more convincing, but it still cannot eliminate future uncertainty."],
      ["Confirmation bias:", "Users may selectively focus on familiar patterns that seem validated by a larger sample."],
      ["Base-rate neglect:", "Broader market conditions and benchmark context should not be ignored."],
      ["Overreliance on one metric:", "Win rate should still be considered alongside return, volatility, and drawdown."],
    ],
  };
}
