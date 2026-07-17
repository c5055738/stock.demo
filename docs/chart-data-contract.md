# Backtest Chart Data Contract

The successful `GET /api/backtest/{symbol}` response includes chart-ready market, moving-average and completed-trade signal data in addition to all existing Step 1 and Step 2 fields. The endpoint path and existing fields remain unchanged.

## New response fields

### `marketPriceSeries`

An array of daily market price points:

```json
{
  "date": "2024-01-02",
  "open": 185.14,
  "high": 188.44,
  "low": 183.89,
  "close": 187.15
}
```

The values are the real OHLC values loaded from the same CSV records used by the backtest and the existing candlestick price endpoint. Values are not synthesised. The series contains the valid market days in the selected backtest date range, sorted from earliest to latest, with no duplicate dates.

### `shortMovingAverageSeries`

An array of `{date, value}` points for the selected `shortPeriod` simple moving average.

### `longMovingAverageSeries`

An array of `{date, value}` points for the selected `longPeriod` simple moving average.

Both arrays reuse the moving-average values already calculated for crossover trade generation. No second SMA implementation is used.

For period `P`, the simple moving average is:

`SMA = sum of the most recent P closing prices / P`

No point is returned until a complete window exists. For `N` unique price records, a period `P` normally produces `N - P + 1` points. The first point is dated with the final market day in the first complete `P`-record window.

### `tradeSignals`

A single chronological array of completed-trade markers:

```json
{
  "date": "2024-03-15",
  "price": 192.31,
  "type": "BUY"
}
```

`type` is either `BUY` or `SELL`.

- Every completed `Trade` creates one `BUY` marker from its `buyDate` and `buyPrice`.
- Every completed `Trade` creates one `SELL` marker from its `sellDate` and `sellPrice`.
- Marker prices and dates therefore match the corresponding Trade Details row.
- `tradeSignals.length` equals `numberOfTrades × 2`.
- Markers are sorted from earliest to latest.
- A position still open at the end of the selected period is not a completed trade and produces no unpaired marker.

## Ordering and rounding

- Market prices, short SMA, long SMA and trade signals are sorted by date from earliest to latest.
- Market dates are unique.
- Calculations retain full Java `double` precision internally.
- OHLC, SMA and signal-price values are rounded once to four decimal places at the API response boundary.
- Non-finite numeric values are rejected rather than emitted as invalid JSON.

## Empty and error behaviour

- A valid backtest with zero completed trades returns an empty `tradeSignals` array.
- When sufficient market data exists, a zero-trade result still returns `marketPriceSeries`, `shortMovingAverageSeries` and `longMovingAverageSeries`.
- If the selected date range contains fewer records than the selected long moving-average period, the existing HTTP 400 behaviour and message remain unchanged.
- Existing backtest validation and HTTP error handling remain unchanged.

## Trading assumptions

- Existing moving-average crossover signals and same-day close execution are unchanged.
- Only completed trades are represented by markers.
- No transaction costs, slippage or taxes are included.
