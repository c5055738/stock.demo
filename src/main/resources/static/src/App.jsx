import { useEffect, useMemo, useState } from "react";
import BacktestControls from "./components/BacktestControls.jsx";
import CandlestickChart from "./components/CandlestickChart.jsx";
import MetricsSection from "./components/MetricsSection.jsx";
import MovingAverageStrategyPanel from "./components/MovingAverageStrategyPanel.jsx";
import PlainLanguagePanel from "./components/PlainLanguagePanel.jsx";
import RiskWarningsPanel from "./components/RiskWarningsPanel.jsx";
import Sidebar from "./components/Sidebar.jsx";
import TradeTable from "./components/TradeTable.jsx";
import {
  DEFAULT_DASHBOARD_STATE,
  LONG_MA_OPTIONS,
  STOCKS,
  STRATEGY_PRESET_DESCRIPTIONS,
  STRATEGY_PRESET_VALUES,
} from "./constants/dashboardConfig.js";
import { useBacktest } from "./hooks/useBacktest.js";
import { useStockPrices } from "./hooks/useStockPrices.js";
import { createMetricChartSpecs } from "./utils/chartUtils.js";
import { subtractYears } from "./utils/dateUtils.js";
import { formatPercentage } from "./utils/formatters.js";
import { getSampleSizeInterpretation, getTradeMetrics } from "./utils/metricUtils.js";

function App() {
  const [symbol, setSymbol] = useState(DEFAULT_DASHBOARD_STATE.symbol);
  const [preset, setPreset] = useState(DEFAULT_DASHBOARD_STATE.preset);
  const [shortPeriod, setShortPeriod] = useState(DEFAULT_DASHBOARD_STATE.shortPeriod);
  const [longPeriod, setLongPeriod] = useState(DEFAULT_DASHBOARD_STATE.longPeriod);
  const [startDate, setStartDate] = useState("");
  const [endDate, setEndDate] = useState("");
  const [activeDateRange, setActiveDateRange] = useState(DEFAULT_DASHBOARD_STATE.dateRange);

  const { prices, error: stockPricesError, isLoading: arePricesLoading } = useStockPrices(symbol);
  const dateBounds = useMemo(
    () => ({ min: prices[0]?.date ?? "", max: prices[prices.length - 1]?.date ?? "" }),
    [prices],
  );
  const { result, error: backtestError, isLoading, runBacktest, resetBacktest } = useBacktest(dateBounds);

  useEffect(() => {
    setStartDate("");
    setEndDate("");
    setActiveDateRange(DEFAULT_DASHBOARD_STATE.dateRange);
    resetBacktest();
  }, [symbol, resetBacktest]);

  useEffect(() => {
    if (arePricesLoading || !dateBounds.min || !dateBounds.max) {
      return;
    }

    setStartDate(dateBounds.min);
    setEndDate(dateBounds.max);
    setActiveDateRange(DEFAULT_DASHBOARD_STATE.dateRange);
  }, [arePricesLoading, dateBounds.max, dateBounds.min]);

  useEffect(() => {
    if (!startDate || !endDate || !dateBounds.min || !dateBounds.max) {
      return undefined;
    }

    if (startDate < dateBounds.min || endDate > dateBounds.max) {
      return undefined;
    }

    const timer = window.setTimeout(() => {
      runBacktest({ symbol, shortPeriod, longPeriod, startDate, endDate });
    }, 0);

    return () => window.clearTimeout(timer);
  }, [dateBounds.max, dateBounds.min, endDate, longPeriod, runBacktest, shortPeriod, startDate, symbol]);

  function handlePresetChange(selectedPreset) {
    setPreset(selectedPreset);
    const values = STRATEGY_PRESET_VALUES[selectedPreset];

    if (values) {
      setShortPeriod(values.shortMa);
      setLongPeriod(values.longMa);
    }
  }

  function handleShortPeriodChange(selectedShortPeriod) {
    setPreset("custom");
    setShortPeriod(selectedShortPeriod);

    if (longPeriod <= selectedShortPeriod) {
      const firstLegalOption = LONG_MA_OPTIONS.find((option) => option.value > selectedShortPeriod);
      if (firstLegalOption) {
        setLongPeriod(firstLegalOption.value);
      }
    }
  }

  function handleLongPeriodChange(selectedLongPeriod) {
    setPreset("custom");
    setLongPeriod(selectedLongPeriod);
  }

  function handleQuickDateRange(range) {
    setActiveDateRange(range.value);

    if (range.value === "MAX") {
      setStartDate(dateBounds.min);
      setEndDate(dateBounds.max);
      return;
    }

    const rangedStartDate = subtractYears(dateBounds.max, range.years);
    setStartDate(rangedStartDate < dateBounds.min ? dateBounds.min : rangedStartDate);
    setEndDate(dateBounds.max);
  }

  function handleSubmit(event) {
    event.preventDefault();
    runBacktest({ symbol, shortPeriod, longPeriod, startDate, endDate });
  }

  const selectedStock = STOCKS.find((stock) => stock.value === symbol) ?? STOCKS[0];
  const derivedMetrics = useMemo(() => getTradeMetrics(result), [result]);
  const metricChartSpecs = useMemo(() => createMetricChartSpecs(result), [result]);
  const sampleSizeInterpretation = useMemo(
    () => getSampleSizeInterpretation(derivedMetrics.trades.length),
    [derivedMetrics.trades.length],
  );
  const appliedStartDate = result?.startDate ?? startDate;
  const appliedEndDate = result?.endDate ?? endDate;
  const tradeDateCopy =
    appliedStartDate && appliedEndDate ? `${appliedStartDate} and ${appliedEndDate}` : "the selected range";
  const tradeDateRangeCopy =
    appliedStartDate && appliedEndDate ? `${appliedStartDate} to ${appliedEndDate}` : "the selected range";
  const formattedWinRate = result ? formatPercentage(Number(derivedMetrics.winRate.toFixed(2))) : "-";
  const sampleSizeCopy = result
    ? `The current win rate is ${formattedWinRate}, based on ${derivedMetrics.wins} winning trades out of ${derivedMetrics.trades.length} completed trades. ${sampleSizeInterpretation.explanation} Historical results do not guarantee future performance.`
    : "Run a backtest to generate a plain-language explanation of the moving average strategy results.";
  const metrics = [
    {
      label: "Trade Activity",
      value: result ? derivedMetrics.trades.length : "-",
      subtitle: `Based on completed trades between ${tradeDateCopy}`,
      valueDetail: `Completed trades from ${tradeDateRangeCopy}`,
      chartTitle: "Monthly trade frequency",
      footer: "Counts the number of completed buy-sell trades generated during the selected backtest period.",
      tone: "neutral",
    },
    {
      label: "Win Rate",
      value: formattedWinRate,
      summary: result ? `${derivedMetrics.wins} Wins / ${derivedMetrics.trades.length} Trades` : "-",
      detail: "Historical win rate",
      footer: "Percentage of profitable completed trades in the selected backtest period.",
      tone: "green",
    },
    {
      label: "Average Return",
      value: result ? formatPercentage(Number(derivedMetrics.averageReturn.toFixed(2))) : "-",
      detail: "Average return per trade",
      footer: "Mean return of all completed trades over time.",
      tone: "green",
    },
    {
      label: "Volatility",
      value: result ? formatPercentage(Number(derivedMetrics.volatility.toFixed(2))) : "-",
      detail: "Historical price volatility",
      footer: "Rolling 20-day standard deviation of returns.",
      tone: "yellow",
    },
    {
      label: "Maximum Drawdown",
      value: result ? formatPercentage(Number(derivedMetrics.maxDrawdown.toFixed(2))) : "-",
      detail: "Historical peak-to-trough decline",
      footer: "Largest percentage drop from a peak to a trough.",
      tone: "red",
    },
  ];
  const visibleError = backtestError || stockPricesError;

  return (
    <div className="app-shell">
      <Sidebar />
      <main className="dashboard">
        <BacktestControls
          activeDateRange={activeDateRange}
          dateBounds={dateBounds}
          endDate={endDate}
          isLoading={isLoading}
          longPeriod={longPeriod}
          onDateRangeChange={handleQuickDateRange}
          onEndDateChange={(value) => {
            setEndDate(value);
            setActiveDateRange("CUSTOM");
          }}
          onLongPeriodChange={handleLongPeriodChange}
          onPresetChange={handlePresetChange}
          onShortPeriodChange={handleShortPeriodChange}
          onStartDateChange={(value) => {
            setStartDate(value);
            setActiveDateRange("CUSTOM");
          }}
          onSubmit={handleSubmit}
          onSymbolChange={setSymbol}
          preset={preset}
          presetDescription={STRATEGY_PRESET_DESCRIPTIONS[preset] ?? ""}
          selectedStock={selectedStock}
          shortPeriod={shortPeriod}
          startDate={startDate}
          symbol={symbol}
        />

        {visibleError && <div className="error">{visibleError}</div>}
        <MetricsSection chartSpecs={metricChartSpecs} metrics={metrics} />
        <MovingAverageStrategyPanel />

        <section className="dashboard-grid">
          <PlainLanguagePanel
            completedTrades={derivedMetrics.trades.length}
            result={result}
            sampleSizeCopy={sampleSizeCopy}
            sampleSizeInterpretation={sampleSizeInterpretation}
          />
          <CandlestickChart priceError={stockPricesError} prices={prices} symbol={symbol} />
          <RiskWarningsPanel result={result} sampleSizeInterpretation={sampleSizeInterpretation} />
        </section>

        {result && <TradeTable trades={result.trades ?? []} />}
      </main>
    </div>
  );
}

export default App;
