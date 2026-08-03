# Financial Metric Definitions

These definitions are the canonical performance rules used by the Spring Boot backend. Headline values in the React dashboard must use the API response and must not be recalculated in the browser.

## Scope and trading assumptions

- Only completed buy-sell trades are included. A position still open at the end of the selected test period is excluded.
- Existing moving-average crossover signals and same-day close execution are retained.
- Entry occurs at the buy-signal day's close. The strategy does not receive the return from the previous close to the entry close.
- Exit occurs at the sell-signal day's close. The return from the previous close to the exit close is included.
- Headline strategy metrics are gross metrics and do not deduct transaction costs, slippage or taxes. Estimated commission and slippage effects are reported separately through `costAnalysis`; stop losses and additional position-sizing rules are not included.
- Percentage metrics are returned in percentage units. For example, `12.5` means `12.5%`.

## Trade Activity

The number of completed buy-sell trades. Open positions are excluded.

## Win Rate

A winning trade has a gross return strictly greater than zero. A break-even trade is not a win.

`win rate (%) = winning completed trades / all completed trades × 100`

The value is `0` when there are no completed trades.

## Average Return per Trade

The arithmetic mean of gross percentage returns for completed trades:

`average return (%) = sum(completed trade return percentages) / completed trade count`

This is not a compounded average. The value is `0` when there are no completed trades.

## Gross Total Return

Completed trade returns are compounded:

`gross total return (%) = (product(1 + trade return decimal) - 1) × 100`

The value is `0` when there are no completed trades.

## Strategy Equity Curve

- The initial equity index is `100`.
- During each completed trade's holding interval, equity follows stock close-to-close returns.
- On cash days, the strategy daily return is `0` and equity is unchanged.
- The buy day does not receive the return into the entry close.
- The sell day includes the return from the preceding close into the exit close.
- An open position at the end of the test period is excluded from the entire curve.

## Daily Strategy Returns

Daily returns are calculated from consecutive points in the unrounded strategy equity curve. Cash days have a return of `0`.

## Annualised Strategy Volatility

Headline volatility is based on daily strategy returns and uses sample standard deviation with an `n - 1` denominator:

`annualised volatility (%) = sample standard deviation(daily strategy returns) × sqrt(252) × 100`

The annualisation convention is 252 trading days. The value is `0` when fewer than two daily returns are available.

## Rolling Volatility

Rolling volatility uses a maximum 20-trading-day window of daily strategy returns. Each point uses the same annualised sample-standard-deviation formula. A point is `0` when its available window contains fewer than two returns.

The current `30.0%` high-volatility behavioural warning threshold is an application-specific decision-support threshold, not a universally applicable investment rule.

## Strategy Drawdown and Maximum Drawdown

For each strategy equity point:

- `running peak = highest strategy equity up to that date`
- `drawdown (%) = (current strategy equity / running peak - 1) × 100`
- `maximum drawdown = minimum daily drawdown`

Maximum drawdown is returned as a negative percentage, such as `-21.73`. It is `0` when there is no decline from a prior equity peak.

## Rounding policy

- Internal calculations retain full Java `double` precision.
- Headline scalar API metrics are rounded once to two decimal places.
- Time-series values are rounded to four decimal places.
- Intermediate equity, return, volatility and drawdown calculations are not repeatedly rounded.
