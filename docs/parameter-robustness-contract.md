# Historical Parameter Robustness Contract

The parameter robustness workflow evaluates whether a historically top-ranked
moving-average combination is supported by later Out-of-Sample performance and
nearby parameter evidence. It is a historical decision-support analysis, not a
parameter recommendation or a prediction of future returns.

The endpoint is independent from the fixed selected-parameter analysis returned
by `GET /api/backtest/{symbol}`:

```text
POST /api/parameter-robustness
```

Required query parameters are `symbol`, `startDate` and `endDate`. Dates use ISO
`YYYY-MM-DD` format. Invalid requests and analysis errors retain the existing
HTTP 400 plain-text error behaviour.

## Market-data preparation and split

Selected market records are sorted from oldest to newest and deduplicated by
market date. The chronological split is based on trading-day records:

```text
splitIndex = floor(totalMarketDayCount * 70 / 100)
```

- Records `[0, splitIndex)` are In-Sample.
- Records `[splitIndex, totalMarketDayCount)` are Out-of-Sample.
- The periods do not overlap and no market record is omitted.
- No random split is used.
- Out-of-Sample values are not used to calculate or rank In-Sample candidates.

## Fixed parameter search space

The Grid Search evaluates exactly 7,830 valid combinations in deterministic
order:

- Short MA: 5 through 50 inclusive.
- Long MA: 20 through 200 inclusive.
- Step: 1 market day.
- Constraint: `shortPeriod < longPeriod`.

The first combination is `5 / 20` and the last is `50 / 200`. Moving averages
are simple moving averages calculated from closing prices. Request-scoped
moving-average precomputation reuses the canonical moving-average calculator
without changing candidate results.

## Common In-Sample evaluation window

Every candidate uses the same 200-market-day In-Sample warm-up:

- In-Sample indices `0–199` provide moving-average history only.
- Index `200` is the first evaluation market record.
- All candidates therefore begin evaluation on the same market date.
- Warm-up trades and returns are excluded from candidate metrics.
- At least 201 In-Sample records and one Out-of-Sample record are required.

Candidate metrics reuse the canonical moving-average, completed-trade and
strategy-performance calculation pipeline. Internal candidate scalar values
retain full finite Java `double` precision for deterministic ranking. Complete
equity, volatility and drawdown time series are not retained for every
candidate.

## Eligibility and deterministic ranking

A candidate is eligible when it contains at least six completed In-Sample
trades. Eligible candidates are fully sorted using these keys in order:

1. Gross total return, descending.
2. Maximum drawdown, descending (a less severe negative drawdown ranks first).
3. Volatility, ascending.
4. Completed-trade count, descending.
5. Short period, ascending.
6. Long period, ascending.

Only deterministic Rank 1 is retained as the historical reference. The wording
“historical reference” deliberately avoids presenting the combination as an
optimal strategy or investment recommendation.

## Frozen Rank-1 Out-of-Sample evaluation

The Rank-1 short and long periods are frozen before Out-of-Sample evaluation.
The evaluation uses 200 In-Sample market records immediately preceding the OOS
period as moving-average warm-up data.

- Warm-up records do not count toward OOS metrics.
- OOS starts without an In-Sample open position.
- Trades require a genuine crossover on or after the OOS start.
- Only trades completed inside the OOS period are included.
- The existing same-day-close execution and canonical performance metrics are
  unchanged.

The backend calculates the Rank-1 performance change as:

```text
grossTotalReturnChangePercentagePoints =
    OOS gross total return - IS gross total return
```

Performance retention and completed-trade evidence remain internal inputs to
the stability assessment even though they are not exposed in the compact API
response.

## Parameter-neighbourhood evidence

The neighbourhood analysis uses the complete Grid Search result. A neighbour is
a candidate within two short-period steps and two long-period steps of Rank 1,
excluding Rank 1 itself.

- A neighbour is eligible with at least six completed trades.
- An eligible neighbour is similar when both returns are positive and its
  In-Sample gross return is at least 80% of the Rank-1 return.
- Similar-neighbour percentage is calculated over eligible neighbours.
- An isolated hotspot requires at least four eligible neighbours, less than
  25% similar neighbours, and a Rank-1 return at least 10 percentage points
  above the median eligible-neighbour return.

Neighbourhood details remain internal evidence and are not exposed in the
compact API contract.

## Stability assessment

The possible grades are:

- `MORE_STABLE`
- `MIXED`
- `FRAGILE`
- `INSUFFICIENT`

The deterministic assessment applies these conditions in order:

1. Evidence is `INSUFFICIENT` for non-finite evidence, non-positive In-Sample
   return, fewer than six completed OOS trades, unavailable retention, fewer
   than four eligible neighbours, unavailable similarity or unavailable hotspot
   assessment.
2. Evidence is `FRAGILE` when Rank 1 is an isolated hotspot, OOS gross return is
   non-positive, performance retention is below 30%, or similar-neighbour
   percentage is below 25%.
3. Evidence is `MORE_STABLE` when OOS return is positive, retention is at least
   70%, similar-neighbour percentage is at least 60%, and Rank 1 is not an
   isolated hotspot.
4. Sufficient evidence that meets neither the fragile nor more-stable rules is
   `MIXED`.

`assessmentReason` is a deterministic machine-readable reason for the selected
grade. The frontend maps known reason codes to neutral plain-language
explanations without recalculating the grade.

## Compact response

An available response contains:

```json
{
  "available": true,
  "unavailableReason": null,
  "testedCombinations": 7830,
  "stabilityGrade": "INSUFFICIENT",
  "assessmentReason": "INSUFFICIENT_OUT_OF_SAMPLE_TRADES",
  "historicalReference": {
    "shortPeriod": 18,
    "longPeriod": 36,
    "inSampleGrossTotalReturn": 62.77773789950791,
    "outOfSampleGrossTotalReturn": 1.1255875047648578,
    "grossTotalReturnChangePercentagePoints": -61.65215039474305
  }
}
```

The numeric values above illustrate the JSON structure and are not hard-coded
results. Actual values depend on the selected symbol and date range.

The response intentionally does not expose:

- Rank 2–5 candidates.
- Raw neighbourhood evidence.
- Performance-retention details.
- Completed-trade counts.
- Internal split dates.

When unavailable, `available` is false, `unavailableReason` is non-null, and
`stabilityGrade`, `assessmentReason` and `historicalReference` are null. An
unavailable result indicates insufficient analysis evidence, not strategy
failure or safety.

## Interpretation limits

- The analysis uses historical data only.
- A stronger grade does not mean that a strategy is safe or likely to succeed.
- A fragile or insufficient grade is not personalised investment advice.
- Grid Search can describe historical parameter evidence but cannot prove the
  absence or presence of overfitting.
- Transaction costs, slippage and taxes are not applied to this parameter
  robustness analysis.
