import {
  DATE_QUICK_RANGES,
  LONG_MA_OPTIONS,
  SHORT_MA_OPTIONS,
  STOCKS,
  STRATEGY_PRESETS,
} from "../constants/dashboardConfig.js";

export default function BacktestControls({
  activeDateRange,
  dateBounds,
  endDate,
  isLoading,
  isRobustnessLoading,
  longPeriod,
  onAnalyseParameterRobustness,
  onDateRangeChange,
  onEndDateChange,
  onLongPeriodChange,
  onPresetChange,
  onShortPeriodChange,
  onStartDateChange,
  onSubmit,
  onSymbolChange,
  preset,
  presetDescription,
  selectedStock,
  shortPeriod,
  startDate,
  symbol,
}) {
  return (
    <section className="top-controls-panel" aria-label={`Backtest controls for ${selectedStock.label}`}>
      <form className="top-controls-form" onSubmit={onSubmit}>
        <div className="form-group">
          <label htmlFor="symbol">Stock</label>
          <select id="symbol" value={symbol} onChange={(event) => onSymbolChange(event.target.value)}>
            {STOCKS.map((stock) => (
              <option key={stock.value} value={stock.value}>
                {stock.label}
              </option>
            ))}
          </select>
        </div>

        <div className="form-group">
          <label htmlFor="strategyPreset">Strategy Preset</label>
          <select
            aria-describedby={presetDescription ? "presetDescription" : undefined}
            id="strategyPreset"
            value={preset}
            onChange={(event) => onPresetChange(event.target.value)}
          >
            {STRATEGY_PRESETS.map((option) => (
              <option key={option.value} value={option.value}>
                {option.label}
              </option>
            ))}
          </select>
        </div>

        <div className="form-group">
          <label htmlFor="shortMa">Short MA</label>
          <select id="shortMa" value={shortPeriod} onChange={(event) => onShortPeriodChange(Number(event.target.value))}>
            {SHORT_MA_OPTIONS.map((option) => (
              <option key={option.value} value={option.value}>
                {option.label}
              </option>
            ))}
          </select>
        </div>

        <div className="form-group">
          <label htmlFor="longMa">Long MA</label>
          <select id="longMa" value={longPeriod} onChange={(event) => onLongPeriodChange(Number(event.target.value))}>
            {LONG_MA_OPTIONS.map((option) => (
              <option disabled={option.value <= shortPeriod} key={option.value} value={option.value}>
                {option.label}
              </option>
            ))}
          </select>
        </div>

        <div className="form-group">
          <label htmlFor="startDate">Start Date</label>
          <input
            id="startDate"
            max={endDate || dateBounds.max}
            min={dateBounds.min}
            type="date"
            value={startDate}
            onChange={(event) => onStartDateChange(event.target.value)}
          />
        </div>

        <div className="form-group">
          <label htmlFor="endDate">End Date</label>
          <input
            id="endDate"
            max={dateBounds.max}
            min={startDate || dateBounds.min}
            type="date"
            value={endDate}
            onChange={(event) => onEndDateChange(event.target.value)}
          />
        </div>

        <div className="form-group quick-range-group">
          <span className="control-label" id="quickRangeLabel">Quick Range</span>
          <div className="date-range-buttons" aria-labelledby="quickRangeLabel">
            {DATE_QUICK_RANGES.map((range) => (
              <button
                aria-pressed={activeDateRange === range.value}
                className={activeDateRange === range.value ? "active" : ""}
                disabled={!dateBounds.min || !dateBounds.max}
                key={range.value}
                type="button"
                onClick={() => onDateRangeChange(range)}
              >
                {range.label}
              </button>
            ))}
          </div>
        </div>

        <div className="top-control-actions">
          <button className="run-backtest-button" type="submit" aria-busy={isLoading} disabled={isLoading || !startDate || !endDate}>
            {isLoading ? "Running..." : "Run Backtest"}
          </button>
          <button
            className="analyse-robustness-button"
            type="button"
            aria-busy={isRobustnessLoading}
            disabled={isRobustnessLoading || !startDate || !endDate}
            onClick={onAnalyseParameterRobustness}
          >
            {isRobustnessLoading ? "Analysing..." : "Run Advanced Analysis"}
          </button>
        </div>

        {presetDescription && <div className="preset-desc" id="presetDescription">{presetDescription}</div>}
      </form>
    </section>
  );
}
