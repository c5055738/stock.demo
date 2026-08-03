# Transaction-Cost Analysis Contract

Successful `GET /api/backtest/{symbol}` responses include a top-level
`costAnalysis` object. Existing headline metrics and Trade Details remain gross
values; cost-adjusted values are supplementary decision-support evidence.

## Request parameters

The backtest endpoint accepts two optional integer query parameters:

| Parameter | Meaning | Default |
| --- | --- | --- |
| `commissionBps` | Estimated commission in basis points per transaction side. | `0` |
| `slippageBps` | Estimated slippage in basis points per transaction side. | `0` |

One basis point is `0.01%`. Both values must be zero or positive, and their sum
must be less than `10000` bps. Invalid values return HTTP 400 with a plain-text
message. Omitting both parameters retains zero-cost behaviour.

```text
costRatePerSide = (commissionBps + slippageBps) / 10000.0
roundTripCostBps = 2 * (commissionBps + slippageBps)
```

## Response fields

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

## Completed-trade cost model

Costs apply only to existing completed Trade objects. Each completed trade has
one BUY side and one SELL side, so `transactionSides` is twice
`completedTrades`. Open positions are excluded. Cost analysis does not change
the existing gross trade prices, returns, dates, moving-average signals or
same-day-close execution.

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
completed trades, all net trade metrics, transaction counts and return
reduction are zero.

```text
returnReductionPercentagePoints = grossTotalReturn - netTotalReturn
```

A positive result means estimated costs reduced strategy performance.
Negligible floating-point negative zero is normalised to zero. API scalar
percentages are rounded once to two decimal places at the response boundary.

## Scope and interpretation

- Top-level headline metrics remain gross.
- Trade Details continue to display gross trade returns.
- The fixed-parameter Out-of-Sample analysis remains gross-only.
- The model does not include taxes or complex position sizing.
- Commission and slippage are transparent estimates and do not represent every
  broker, security, trading venue or market condition.
- Historical cost-adjusted performance does not predict future returns.

