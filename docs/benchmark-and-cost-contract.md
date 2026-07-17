# Benchmark and transaction-cost contract

Successful `GET /api/backtest/{symbol}` responses now include `costAnalysis`
and `benchmarkComparison`. All existing fields remain backward compatible. In
particular, the top-level headline metrics, Trade Details, explanations,
warnings, chart data, and Out-of-Sample analysis remain gross values under their
existing definitions.

## Request parameters

The backtest endpoint accepts two optional integer query parameters:

| Parameter | Meaning | Default |
| --- | --- | --- |
| `commissionBps` | Commission in basis points per transaction side. | `0` |
| `slippageBps` | Estimated slippage in basis points per transaction side. | `0` |

One basis point is `0.01%`. Both values must be zero or positive, and their sum
must be less than `10000` bps. Invalid values return HTTP 400 with a plain-text
message. Requests that omit both parameters retain zero-cost behaviour.

```text
costRatePerSide = (commissionBps + slippageBps) / 10000.0
roundTripCostBps = 2 * (commissionBps + slippageBps)
```

## Strategy cost analysis

`costAnalysis` contains:

- `commissionBpsPerSide`
- `slippageBpsPerSide`
- `totalCostBpsPerSide`
- `roundTripCostBps`
- `completedTrades`
- `transactionSides`
- `grossTotalReturn`
- `netTotalReturn`
- `returnReductionPercentagePoints`
- `grossAverageTradeReturn`
- `netAverageTradeReturn`
- `grossWinRate`
- `netWinRate`

Costs apply only to existing completed Trade objects. Each completed trade has
one BUY side and one SELL side; therefore `transactionSides` is twice
`completedTrades`. Open positions are excluded and existing gross trade prices,
returns, dates, and same-day-close execution are not changed.

For each completed trade:

```text
effectiveBuyPrice = buyPrice * (1 + costRatePerSide)
effectiveSellPrice = sellPrice * (1 - costRatePerSide)
netTradeReturn = effectiveSellPrice / effectiveBuyPrice - 1
```

Net total return compounds the unrounded net trade returns in trade order:

```text
netTotalReturn = product(1 + netTradeReturn) - 1
```

`netAverageTradeReturn` is their arithmetic mean. `netWinRate` is the percentage
of completed trades whose net return is strictly greater than zero. With no
completed trades, all net trade metrics, transaction counts, and return
reduction are zero.

```text
returnReductionPercentagePoints = grossTotalReturn - netTotalReturn
```

A positive result means estimated costs reduced strategy performance. Negligible
floating-point negative zero is normalized to zero. API scalar percentages are
rounded to two decimals only at the response boundary.

## Buy-and-Hold benchmark

`benchmarkComparison` contains:

- `benchmarkType` (`BUY_AND_HOLD`)
- `startDate`, `endDate`, and `marketDayCount`
- `entryPrice` and `exitPrice`
- `benchmarkGrossTotalReturn` and `benchmarkNetTotalReturn`
- `benchmarkVolatility` and `benchmarkMaxDrawdown`
- `strategyGrossTotalReturn` and `strategyNetTotalReturn`
- `grossExcessReturnPercentagePoints` and `netExcessReturnPercentagePoints`
- `grossComparisonOutcome` and `netComparisonOutcome`

The benchmark uses exactly the full backtest's selected market records. It buys
at the first valid market day's close, sells at the final valid market day's
close, and remains fully invested between them. It does not use MA warm-up data
or records outside the selected range.

```text
benchmarkGrossTotalReturn = lastClose / firstClose - 1

benchmarkEffectiveBuy = firstClose * (1 + costRatePerSide)
benchmarkEffectiveSell = lastClose * (1 - costRatePerSide)
benchmarkNetTotalReturn = benchmarkEffectiveSell / benchmarkEffectiveBuy - 1
```

The net benchmark therefore has exactly one BUY cost and one SELL cost.
Entry/exit prices are rounded to four decimals; API scalar performance values
are rounded to two decimals.

Benchmark volatility uses full-invested close-to-close daily returns, sample
standard deviation with the `n - 1` denominator, and annualisation by
`sqrt(252) * 100`. Fewer than two daily returns produces zero volatility.

Benchmark equity starts at 100 and follows each close relative to the first
close. Maximum drawdown is the most negative value of:

```text
currentEquity / runningPeak - 1
```

These volatility and drawdown calculations reuse the same canonical convention
as the strategy performance calculator.

## Excess return and outcome

```text
grossExcessReturnPercentagePoints =
    strategyGrossTotalReturn - benchmarkGrossTotalReturn

netExcessReturnPercentagePoints =
    strategyNetTotalReturn - benchmarkNetTotalReturn
```

Outcomes are determined from the corresponding excess return after it has been
rounded to two decimals:

- positive: `OUTPERFORMED`
- negative: `UNDERPERFORMED`
- zero: `EQUAL`

This prevents a displayed `0.00` difference from receiving a contradictory
outcome.

## Scope and interpretation

Top-level headline metrics remain gross. Step 4 Out-of-Sample metrics remain
gross-only; this step does not add benchmark or costs to OOS evaluation. The
model excludes taxes and complex position sizing. Commission and slippage are
transparent estimates and do not represent every broker, security, venue, or
market condition. Historical benchmark outperformance does not predict future
performance.
