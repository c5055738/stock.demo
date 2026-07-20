import { useEffect, useMemo, useRef, useState } from "react";
import BacktestControls from "./components/BacktestControls.jsx";
import DashboardShell from "./components/DashboardShell.jsx";
import ExplanationMarketRiskSection from "./components/ExplanationMarketRiskSection.jsx";
import HistoricalParameterAnalysisPanel from "./components/HistoricalParameterAnalysisPanel.jsx";
import MetricsSection from "./components/MetricsSection.jsx";
import ResultsWorkspace from "./components/ResultsWorkspace.jsx";
import StrategyAnalysisSection from "./components/StrategyAnalysisSection.jsx";
import TradeTable from "./components/TradeTable.jsx";
import {
  DEFAULT_DASHBOARD_STATE,
  LONG_MA_OPTIONS,
  STOCKS,
  STRATEGY_PRESET_DESCRIPTIONS,
  STRATEGY_PRESET_VALUES,
} from "./constants/dashboardConfig.js";
import { useBacktest } from "./hooks/useBacktest.js";
import { useParameterRobustness } from "./hooks/useParameterRobustness.js";
import { useStockPrices } from "./hooks/useStockPrices.js";
import { createMetricChartSpecs } from "./utils/chartUtils.js";
import { subtractYears } from "./utils/dateUtils.js";
import { formatPercentage } from "./utils/formatters.js";
import { getSampleSizeInterpretation, getSupportingTradeMetrics } from "./utils/metricUtils.js";

function App() {
  const [symbol, setSymbol] = useState(DEFAULT_DASHBOARD_STATE.symbol);
  const [preset, setPreset] = useState(DEFAULT_DASHBOARD_STATE.preset);
  const [shortPeriod, setShortPeriod] = useState(DEFAULT_DASHBOARD_STATE.shortPeriod);
  const [longPeriod, setLongPeriod] = useState(DEFAULT_DASHBOARD_STATE.longPeriod);
  const [startDate, setStartDate] = useState("");
  const [endDate, setEndDate] = useState("");
  const [activeDateRange, setActiveDateRange] = useState(DEFAULT_DASHBOARD_STATE.dateRange);
  const advancedAnalysisPanelRef = useRef(null);

  const { prices, error: stockPricesError, isLoading: arePricesLoading } = useStockPrices(symbol);
  const dateBounds = useMemo(
    () => ({ min: prices[0]?.date ?? "", max: prices[prices.length - 1]?.date ?? "" }),
    [prices],
  );
  const { result, error: backtestError, isLoading, runBacktest, resetBacktest } = useBacktest(dateBounds);
  const {
    result: robustnessResult,
    error: robustnessError,
    isLoading: isRobustnessLoading,
    analyseParameterRobustness,
    resetParameterRobustness,
  } = useParameterRobustness();

  useEffect(() => {
    resetParameterRobustness();
  }, [endDate, resetParameterRobustness, startDate, symbol]);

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

  function handleAnalyseParameterRobustness() {
    analyseParameterRobustness({ symbol, startDate, endDate });

    requestAnimationFrame(() => {
      const prefersReducedMotion = window.matchMedia("(prefers-reduced-motion: reduce)").matches;

      advancedAnalysisPanelRef.current?.scrollIntoView({
        behavior: prefersReducedMotion ? "auto" : "smooth",
        block: "start",
      });
    });
  }

  const selectedStock = STOCKS.find((stock) => stock.value === symbol) ?? STOCKS[0];
  const supportingMetrics = useMemo(() => getSupportingTradeMetrics(result), [result]);
  const metricChartSpecs = useMemo(() => createMetricChartSpecs(result), [result]);
  const sampleSizeInterpretation = useMemo(
    () => getSampleSizeInterpretation(result?.numberOfTrades ?? 0),
    [result?.numberOfTrades],
  );
  const appliedStartDate = result?.startDate ?? startDate;
  const appliedEndDate = result?.endDate ?? endDate;
  const tradeDateCopy =
    appliedStartDate && appliedEndDate ? `${appliedStartDate} and ${appliedEndDate}` : "the selected range";
  const tradeDateRangeCopy =
    appliedStartDate && appliedEndDate ? `${appliedStartDate} to ${appliedEndDate}` : "the selected range";
  const formattedWinRate = result ? formatPercentage(result.winRate) : "-";
  const metrics = [
    {
      label: "Trade Activity",
      value: result ? result.numberOfTrades : "-",
      subtitle: `Based on completed trades between ${tradeDateCopy}`,
      valueDetail: `Completed trades from ${tradeDateRangeCopy}`,
      chartTitle: "Monthly trade frequency",
      footer: "Counts the number of completed buy-sell trades generated during the selected backtest period.",
      tone: "neutral",
    },
    {
      label: "Win Rate",
      value: formattedWinRate,
      summary: result ? `${supportingMetrics.wins} Wins / ${result.numberOfTrades} Trades` : "-",
      detail: "Historical win rate",
      footer: "Percentage of profitable completed trades in the selected backtest period.",
      tone: "green",
    },
    {
      label: "Average Return",
      value: result ? formatPercentage(result.averageReturn) : "-",
      detail: "Average return per trade",
      footer: "Mean return of all completed trades over time.",
      tone: "green",
    },
    {
      label: "Volatility",
      value: result ? formatPercentage(result.volatility) : "-",
      detail: "Annualised strategy volatility",
      footer: "Rolling 20-trading-day annualised standard deviation of daily strategy returns.",
      tone: "yellow",
    },
    {
      label: "Maximum Drawdown",
      value: result ? formatPercentage(result.maxDrawdown) : "-",
      detail: "Historical peak-to-trough decline",
      footer: "Largest peak-to-trough decline in the strategy equity curve.",
      tone: "red",
    },
  ];
  const visibleError = backtestError || stockPricesError;

  return (
    <DashboardShell
      controls={(
        <BacktestControls
          activeDateRange={activeDateRange}
          dateBounds={dateBounds}
          endDate={endDate}
          isLoading={isLoading}
          isRobustnessLoading={isRobustnessLoading}
          longPeriod={longPeriod}
          onAnalyseParameterRobustness={handleAnalyseParameterRobustness}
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
      )}
    >
      <ResultsWorkspace
        endDate={endDate}
        error={visibleError}
        isLoading={isLoading || arePricesLoading}
        result={result}
        startDate={startDate}
        symbol={symbol}
      >
        <MetricsSection chartSpecs={metricChartSpecs} metrics={metrics} />
        <StrategyAnalysisSection result={result} />

        <HistoricalParameterAnalysisPanel
          error={robustnessError}
          isLoading={isRobustnessLoading}
          panelRef={advancedAnalysisPanelRef}
          result={robustnessResult}
        />

        <ExplanationMarketRiskSection
          completedTrades={result?.numberOfTrades ?? 0}
          priceError={stockPricesError}
          prices={prices}
          result={result}
          sampleSizeInterpretation={sampleSizeInterpretation}
          symbol={symbol}
        />

        {result && <TradeTable trades={result.trades ?? []} />}
      </ResultsWorkspace>
    </DashboardShell>
  );
}

export default App;
