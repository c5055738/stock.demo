# Out-of-Sample analysis contract

The successful `GET /api/backtest/{symbol}` response includes a top-level
`outOfSampleAnalysis` object. All pre-existing response fields remain unchanged.
The selected `shortPeriod` and `longPeriod` are fixed before evaluation and are
used unchanged in both periods. This analysis does not perform Grid Search or
parameter optimisation.

## Fields

| Field | Meaning |
| --- | --- |
| `available` | Whether both evaluation periods can be calculated. |
| `unavailableReason` | `null` when available; otherwise the machine-readable reason described below. |
| `evaluationMode` | Always `FIXED_SELECTED_PARAMETERS`. |
| `splitMethod` | Always `TRADING_DAY_COUNT`. |
| `inSampleRatio` | `0.70`. |
| `outOfSampleRatio` | `0.30`. |
| `shortPeriod` | The request's fixed short simple-moving-average period. |
| `longPeriod` | The request's fixed long simple-moving-average period. |
| `inSample` | In-Sample period boundaries, trading-day count, and metrics, or `null` when unavailable. |
| `outOfSample` | Out-of-Sample period boundaries, trading-day count, and metrics, or `null` when unavailable. |
| `comparison` | Period changes and robustness assessment, or `null` when unavailable. |

Each period contains `startDate`, `endDate`, `marketDayCount`, and `metrics`.
The metrics are `numberOfTrades`, `winRate`, `averageReturn`,
`grossTotalReturn`, `volatility`, and `maxDrawdown`. Their canonical definitions
and two-decimal scalar rounding policy are documented in
`docs/metric-definitions.md` and are calculated by the same performance
calculator used for the full-range response.

## Trading-day split

The input is the successful full-range backtest's selected market records,
sorted from oldest to newest and deduplicated by market date. The split index is:

```text
splitIndex = floor(totalMarketDayCount * 0.70)
```

Records `[0, splitIndex)` are In-Sample. Records
`[splitIndex, totalMarketDayCount)` are Out-of-Sample. The periods therefore do
not overlap, omit no market date, and are based on trading records rather than
calendar-day duration. The In-Sample end is the market record immediately before
the Out-of-Sample start.

## OOS warm-up and position boundaries

The OOS moving averages may use at most `longPeriod - 1` records immediately
before the OOS start. These records are historical warm-up data only:

- they do not count toward OOS `marketDayCount`;
- they do not contribute to OOS metrics;
- they cannot create an OOS trade;
- no In-Sample open position is carried across the split.

OOS starts flat. A BUY requires a genuine crossover on or after the OOS start;
an earlier crossover does not cause a synthetic BUY on the first OOS day. Both
the BUY and SELL dates of every OOS trade must be inside the OOS period. An open
position at either period's end is excluded under the existing completed-trade
policy. This preserves the existing same-day-close execution model without
look-ahead or cross-boundary position contamination.

## Comparison fields

All non-null comparison percentages are rounded to two decimal places at the API
boundary:

```text
grossTotalReturnChangePercentagePoints = OOS grossTotalReturn - IS grossTotalReturn
winRateChangePercentagePoints = OOS winRate - IS winRate
volatilityChangePercentagePoints = OOS volatility - IS volatility
maxDrawdownDeteriorationPercentagePoints = abs(OOS maxDrawdown) - abs(IS maxDrawdown)
```

A positive drawdown deterioration means the OOS drawdown was more severe. Only
when IS gross total return is positive are the following values calculated:

```text
performanceRetentionPercentage = OOS grossTotalReturn / IS grossTotalReturn * 100
oosReturnDeclinePercentage =
    (IS grossTotalReturn - OOS grossTotalReturn) / abs(IS grossTotalReturn) * 100
```

When IS gross total return is zero or negative, both fields are `null`; zero is
never used as a denominator.

## Robustness grade

`robustnessGrade` uses these deterministic rules in order:

1. `INSUFFICIENT_DATA` when either period has fewer than five completed trades.
2. `INCONCLUSIVE` when IS gross total return is not positive.
3. `HIGH` when OOS gross total return is zero or negative.
4. `LOW` when OOS return decline is at most 10%.
5. `MODERATE` when OOS return decline is greater than 10% and at most 40%.
6. `HIGH` when OOS return decline is greater than 40%.

`reasons` contains deterministic plain-English explanations for the selected
grade. This is a decision-support indicator of robustness/generalisation, not
scientific proof of overfitting. Small trade samples remain a material
limitation.

## Insufficient data and existing errors

If the complete selected range contains fewer than `longPeriod` records, the
endpoint keeps its existing HTTP 400 behaviour and message. If the full-range
backtest is valid but the 70% In-Sample segment contains fewer than `longPeriod`
records, the full response remains HTTP 200 and contains:

```json
{
  "available": false,
  "unavailableReason": "INSUFFICIENT_IN_SAMPLE_MARKET_DAYS",
  "inSample": null,
  "outOfSample": null,
  "comparison": null
}
```

No metric or comparison field returns `NaN` or infinity.

## Trading assumptions

Both periods use completed trades only and the existing moving-average crossover
signals with same-day close execution. The analysis excludes open positions,
transaction costs, slippage, and taxes.
