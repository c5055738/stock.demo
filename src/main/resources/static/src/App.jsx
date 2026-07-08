import { useEffect, useMemo, useRef, useState } from "react";
import Chart from "chart.js/auto";
import {
  CandlestickSeries,
  ColorType,
  CrosshairMode,
  HistogramSeries,
  createChart,
} from "lightweight-charts";

const stocks = [
  { value: "AAPL", label: "Apple, Inc. (AAPL)" },
  { value: "INTC", label: "Intel, Inc. (INTC)" },
  { value: "NFLX", label: "Netflix, Inc. (NFLX)" },
  { value: "NVDA", label: "NVIDIA, Inc. (NVDA)" },
  { value: "TSLA", label: "Tesla, Inc. (TSLA)" },
  { value: "TSMC", label: "TSMC, Inc. (TSMC)" },
];

const ranges = [
  { value: "1D", label: "1D" },
  { value: "5D", label: "5D" },
  { value: "1M", label: "1M" },
  { value: "6M", label: "6M" },
  { value: "1Y", label: "1Y" },
  { value: "5Y", label: "5Y" },
  { value: "MAX", label: "Max" },
];

const strategyPresetDescriptions = {
  "5_20":
    "Best for short-term trading and capturing quick momentum. High trading frequency allows it to catch sudden price spikes, but it is highly susceptible to market noise and false breakouts (whipsaws).",
  "20_50":
    "The top choice for retail investors and mid-term swing trading. Ideal for capturing large price swings in volatile stocks like Tesla or Meta, effectively filtering out short-term daily fluctuations.",
  "50_200":
    "Known as the 'Golden Cross', a key long-term indicator for institutions. Perfect for long-term passive investors. It excels at completely avoiding historic market crashes (e.g., the 2000 Dot-com bubble), though it responds slower to trend changes.",
  "10_100":
    "Designed for steady mid-to-long term portfolio allocation. It balances short-term sensitivity with reliable long-term downside protection.",
};

const strategyPresetValues = {
  "5_20": { shortMa: "5", longMa: "20" },
  "20_50": { shortMa: "20", longMa: "50" },
  "50_200": { shortMa: "50", longMa: "200" },
  "10_100": { shortMa: "10", longMa: "100" },
};

const dateQuickRanges = [
  { value: "1Y", label: "1Y", years: 1 },
  { value: "3Y", label: "3Y", years: 3 },
  { value: "5Y", label: "5Y", years: 5 },
  { value: "MAX", label: "Max", years: null },
];

function formatPercentage(value) {
  return value === undefined || value === null ? "-" : `${value}%`;
}

function formatFixed(value, digits = 2) {
  return typeof value === "number" ? value.toFixed(digits) : "-";
}

function formatCompactNumber(value) {
  return typeof value === "number" ? new Intl.NumberFormat("en-US").format(value) : "-";
}

function formatChartDate(value) {
  if (!value) {
    return "-";
  }

  const [year, month, day] = String(value).split("-");

  if (!year || !month || !day) {
    return String(value);
  }

  return `${day}/${month}/${year}`;
}

function formatMiniChartDate(value) {
  if (!value) {
    return "";
  }

  const date = new Date(`${value}T00:00:00`);

  if (Number.isNaN(date.getTime())) {
    return String(value);
  }

  return date.toLocaleString("en-US", { month: "short", year: "2-digit" });
}

function formatDateInput(date) {
  return date.toISOString().slice(0, 10);
}

function subtractYears(dateValue, years) {
  const date = new Date(`${dateValue}T00:00:00`);
  date.setFullYear(date.getFullYear() - years);
  return formatDateInput(date);
}

function subtractRange(date, range) {
  const nextDate = new Date(date);

  switch (range) {
    case "1D":
      nextDate.setDate(nextDate.getDate() - 1);
      return nextDate;
    case "5D":
      nextDate.setDate(nextDate.getDate() - 5);
      return nextDate;
    case "1M":
      nextDate.setMonth(nextDate.getMonth() - 1);
      return nextDate;
    case "6M":
      nextDate.setMonth(nextDate.getMonth() - 6);
      return nextDate;
    case "1Y":
      nextDate.setFullYear(nextDate.getFullYear() - 1);
      return nextDate;
    case "5Y":
      nextDate.setFullYear(nextDate.getFullYear() - 5);
      return nextDate;
    default:
      return null;
  }
}

function filterPricesByRange(prices, range) {
  if (range === "MAX" || prices.length === 0) {
    return prices;
  }

  if (range === "1D") {
    return prices.slice(-1);
  }

  const latestDate = new Date(prices[prices.length - 1].date);
  const startDate = subtractRange(latestDate, range);

  return prices.filter((price) => new Date(price.date) >= startDate);
}

function calculateStandardDeviation(values) {
  if (values.length === 0) {
    return 0;
  }

  const average = values.reduce((sum, value) => sum + value, 0) / values.length;
  const variance = values.reduce((sum, value) => sum + (value - average) ** 2, 0) / values.length;
  return Math.sqrt(variance);
}

function getTradeDate(trade) {
  return trade.sellDate ?? trade.exitDate ?? trade.buyDate ?? trade.entryDate ?? "";
}

function getTradeReturn(trade) {
  return trade.returnPercentage ?? trade.returnPercent ?? 0;
}

function groupTradesByMonth(trades) {
  const buckets = new Map();

  trades.forEach((trade) => {
    const date = getTradeDate(trade);
    const label = date ? new Date(`${date}T00:00:00`).toLocaleString("en-US", { month: "short", year: "2-digit" }) : "N/A";
    buckets.set(label, (buckets.get(label) ?? 0) + 1);
  });

  return {
    labels: Array.from(buckets.keys()),
    data: Array.from(buckets.values()),
  };
}

function getRollingVolatilitySeries(trades, windowSize = 4) {
  return trades.map((trade, index) => {
    const windowReturns = trades.slice(Math.max(0, index - windowSize + 1), index + 1).map(getTradeReturn);
    return {
      label: getTradeDate(trade) || `Trade ${index + 1}`,
      value: Number(calculateStandardDeviation(windowReturns).toFixed(2)),
    };
  });
}

function getDrawdownSeries(trades) {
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

function getAverageReturnByPeriod(trades) {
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

function getTradeMetrics(backtestData) {
  const trades = backtestData?.trades ?? backtestData?.tradeHistory ?? [];
  const returns = trades.map(getTradeReturn);
  const wins = returns.filter((value) => value > 0).length;
  const losses = Math.max(0, trades.length - wins);
  const winRate = trades.length > 0 ? (wins / trades.length) * 100 : 0;
  const averageReturn = returns.length > 0 ? returns.reduce((sum, value) => sum + value, 0) / returns.length : 0;
  const drawdownSeries = getDrawdownSeries(trades);
  const maxDrawdown = drawdownSeries.length > 0 ? Math.min(...drawdownSeries.map((point) => point.value)) : 0;
  const volatilitySeries = getRollingVolatilitySeries(trades);
  const volatility = volatilitySeries.length > 0 ? volatilitySeries[volatilitySeries.length - 1].value : backtestData?.volatility ?? 0;

  return {
    trades,
    wins,
    losses,
    winRate,
    averageReturn,
    volatility,
    maxDrawdown,
  };
}

function getSampleSizeInterpretation(completedTrades) {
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

function updateMetricCharts(backtestData) {
  const { trades, wins, losses, winRate } = getTradeMetrics(backtestData);
  const tradeFrequency = groupTradesByMonth(trades);
  const volatilitySeries = getRollingVolatilitySeries(trades);
  const drawdownSeries = getDrawdownSeries(trades);

  return {
    "Trade Activity": {
      type: "bar",
      labels: tradeFrequency.labels.length > 0 ? tradeFrequency.labels : ["No trades"],
      data: tradeFrequency.data.length > 0 ? tradeFrequency.data : [0],
      color: "#1d6dff",
      axisSuffix: "",
    },
    "Win Rate": {
      type: "doughnut",
      labels: ["Wins", "Losses"],
      data: trades.length > 0 ? [wins, losses] : [0, 0],
      color: "#ff2d55",
      mutedColor: "#20e38a",
      centerText: trades.length > 0 ? `${winRate.toFixed(2)}%` : "-",
      sideLabels: [
        ["Wins", trades.length > 0 ? wins : "-"],
        ["Losses", trades.length > 0 ? losses : "-"],
      ],
    },
    "Average Return": {
      type: "bar",
      indexAxis: "y",
      labels: ["1M", "3M", "6M", "1Y", "All Time"],
      data: getAverageReturnByPeriod(trades),
      color: "#57df74",
      axisSuffix: "%",
    },
    Volatility: {
      type: "line",
      labels: volatilitySeries.length > 0 ? volatilitySeries.map((point) => formatMiniChartDate(point.label)) : ["No trades"],
      data: volatilitySeries.length > 0 ? volatilitySeries.map((point) => point.value) : [0],
      color: "#f5d90a",
      fill: true,
      axisSuffix: "%",
    },
    "Maximum Drawdown": {
      type: "line",
      labels: drawdownSeries.length > 0 ? drawdownSeries.map((point) => formatMiniChartDate(point.label)) : ["No trades"],
      data: drawdownSeries.length > 0 ? drawdownSeries.map((point) => point.value) : [0],
      color: "#ff3b3b",
      fill: true,
      suggestedMax: 0,
      axisSuffix: "%",
    },
  };
}

function App() {
  const [symbol, setSymbol] = useState("AAPL");
  const [shortPeriod, setShortPeriod] = useState(20);
  const [longPeriod, setLongPeriod] = useState(50);
  const [result, setResult] = useState(null);
  const [error, setError] = useState("");
  const [isLoading, setIsLoading] = useState(false);
  const [dateBounds, setDateBounds] = useState({ min: "", max: "" });
  const [startDate, setStartDate] = useState("");
  const [endDate, setEndDate] = useState("");
  const [activeDateRange, setActiveDateRange] = useState("MAX");

  async function fetchBacktest(selectedSymbol, selectedShortPeriod, selectedLongPeriod, selectedStartDate, selectedEndDate) {
    setError("");
    setShortPeriod(selectedShortPeriod);
    setLongPeriod(selectedLongPeriod);

    if (selectedShortPeriod >= selectedLongPeriod) {
      setError("Short MA Period must be smaller than Long MA Period.");
      return;
    }

    if (selectedStartDate && selectedEndDate && selectedStartDate > selectedEndDate) {
      setError("Start Date must be on or before End Date.");
      return;
    }

    if (
      dateBounds.min &&
      dateBounds.max &&
      ((selectedStartDate && selectedStartDate < dateBounds.min) || (selectedEndDate && selectedEndDate > dateBounds.max))
    ) {
      setError("Start Date and End Date must be within the available CSV date range.");
      return;
    }

    setIsLoading(true);

    try {
      const params = new URLSearchParams({
        shortPeriod: String(selectedShortPeriod),
        longPeriod: String(selectedLongPeriod),
      });

      if (selectedStartDate) {
        params.set("startDate", selectedStartDate);
      }

      if (selectedEndDate) {
        params.set("endDate", selectedEndDate);
      }

      const response = await fetch(`/api/backtest/${selectedSymbol}?${params}`);

      if (!response.ok) {
        const message = await response.text();
        throw new Error(message || "Backend returned an error. Please check your CSV file or parameters.");
      }

      setResult(await response.json());
    } catch (fetchError) {
      setError(fetchError.message);
    } finally {
      setIsLoading(false);
    }
  }

  useEffect(() => {
    const strategyPreset = document.getElementById("strategyPreset");
    const shortMa = document.getElementById("shortMa");
    const longMa = document.getElementById("longMa");
    const presetDesc = document.getElementById("presetDesc");

    if (!strategyPreset || !shortMa || !longMa || !presetDesc) {
      return undefined;
    }

    let isApplyingPreset = false;

    function syncReactState() {
      setShortPeriod(Number(shortMa.value));
      setLongPeriod(Number(longMa.value));
    }

    function renderPresetDescription() {
      const description = strategyPresetDescriptions[strategyPreset.value] ?? "";
      presetDesc.textContent = description;
      presetDesc.hidden = description.length === 0;
    }

    function validateLongMaOptions() {
      const selectedShortValue = Number(shortMa.value);
      let firstLegalValue = "";

      Array.from(longMa.options).forEach((option) => {
        const isDisabled = Number(option.value) <= selectedShortValue;
        option.disabled = isDisabled;
        option.style.color = isDisabled ? "#ccc" : "";

        if (!isDisabled && firstLegalValue === "") {
          firstLegalValue = option.value;
        }
      });

      if (longMa.selectedOptions[0]?.disabled && firstLegalValue !== "") {
        longMa.value = firstLegalValue;
      }

      syncReactState();
    }

    function applyPreset() {
      const selectedPreset = strategyPreset.value;
      const presetValues = strategyPresetValues[selectedPreset];

      isApplyingPreset = true;

      if (presetValues) {
        shortMa.value = presetValues.shortMa;
        longMa.value = presetValues.longMa;
      }

      renderPresetDescription();
      validateLongMaOptions();
      isApplyingPreset = false;
    }

    function switchToManual() {
      if (!isApplyingPreset) {
        strategyPreset.value = "custom";
        renderPresetDescription();
      }

      validateLongMaOptions();
    }

    strategyPreset.addEventListener("change", applyPreset);
    shortMa.addEventListener("change", switchToManual);
    longMa.addEventListener("change", switchToManual);

    applyPreset();

    return () => {
      strategyPreset.removeEventListener("change", applyPreset);
      shortMa.removeEventListener("change", switchToManual);
      longMa.removeEventListener("change", switchToManual);
    };
  }, []);

  useEffect(() => {
    let isMounted = true;

    async function fetchDateBounds() {
      setDateBounds({ min: "", max: "" });
      setStartDate("");
      setEndDate("");
      setResult(null);

      try {
        const response = await fetch(`/api/stocks/${symbol}/prices`);

        if (!response.ok) {
          throw new Error("Could not load available date range for this stock.");
        }

        const prices = await response.json();
        const firstDate = prices[0]?.date ?? "";
        const lastDate = prices[prices.length - 1]?.date ?? "";

        if (isMounted) {
          setDateBounds({ min: firstDate, max: lastDate });
          setStartDate(firstDate);
          setEndDate(lastDate);
          setActiveDateRange("MAX");
        }
      } catch (dateError) {
        if (isMounted) {
          setError(dateError.message);
          setDateBounds({ min: "", max: "" });
          setStartDate("");
          setEndDate("");
        }
      }
    }

    fetchDateBounds();

    return () => {
      isMounted = false;
    };
  }, [symbol]);

  useEffect(() => {
    if (!startDate || !endDate || !dateBounds.min || !dateBounds.max) {
      return undefined;
    }

    if (startDate < dateBounds.min || endDate > dateBounds.max) {
      return undefined;
    }

    const timer = window.setTimeout(() => {
      const selectedShortPeriod = Number(document.getElementById("shortMa")?.value ?? shortPeriod);
      const selectedLongPeriod = Number(document.getElementById("longMa")?.value ?? longPeriod);
      fetchBacktest(symbol, selectedShortPeriod, selectedLongPeriod, startDate, endDate);
    }, 0);

    return () => window.clearTimeout(timer);
  }, [symbol, shortPeriod, longPeriod, startDate, endDate, dateBounds.min, dateBounds.max]);

  function applyQuickDateRange(range) {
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

  async function runBacktest(event) {
    event.preventDefault();

    const selectedShortPeriod = Number(document.getElementById("shortMa")?.value ?? shortPeriod);
    const selectedLongPeriod = Number(document.getElementById("longMa")?.value ?? longPeriod);

    fetchBacktest(symbol, selectedShortPeriod, selectedLongPeriod, startDate, endDate);
  }

  const selectedStock = stocks.find((stock) => stock.value === symbol) ?? stocks[0];
  const derivedMetrics = useMemo(() => getTradeMetrics(result), [result]);
  const metricChartSpecs = useMemo(() => updateMetricCharts(result), [result]);
  const sampleSizeInterpretation = useMemo(
    () => getSampleSizeInterpretation(derivedMetrics.trades.length),
    [derivedMetrics.trades.length]
  );
  const appliedStartDate = result?.startDate ?? startDate;
  const appliedEndDate = result?.endDate ?? endDate;
  const tradeDateCopy = appliedStartDate && appliedEndDate ? `${appliedStartDate} and ${appliedEndDate}` : "the selected range";
  const tradeDateRangeCopy = appliedStartDate && appliedEndDate ? `${appliedStartDate} to ${appliedEndDate}` : "the selected range";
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

  return (
    <div className="app-shell">
      <aside className="sidebar" aria-label="Dashboard navigation">
        <div className="sidebar-logo">S</div>
        <div className="sidebar-icon active">▣</div>
        <div className="sidebar-icon">⌁</div>
        <div className="sidebar-icon">⚙</div>
        <div className="sidebar-spacer" />
        <div className="sidebar-icon">?</div>
      </aside>

      <main className="dashboard">
        <section className="strategy-banner">
          <div className="strategy-title">
            <span className="strategy-icon">↗</span>
            <div>
              <h1>Stock Strategy Backtest</h1>
              <p>{selectedStock.label}</p>
            </div>
          </div>

          <form className="form-row" onSubmit={runBacktest}>
            <div className="form-group">
              <label htmlFor="symbol">Stock</label>
              <select id="symbol" value={symbol} onChange={(event) => setSymbol(event.target.value)}>
                {stocks.map((stock) => (
                  <option key={stock.value} value={stock.value}>
                    {stock.label}
                  </option>
                ))}
              </select>
            </div>

            <div className="form-group">
              <label htmlFor="strategyPreset">Strategy Preset</label>
              <select id="strategyPreset" defaultValue="custom">
                <option value="custom">Manual (Custom Setup)</option>
                <option value="5_20">5 / 20 (Aggressive Momentum)</option>
                <option value="20_50">20 / 50 (Standard Swing)</option>
                <option value="50_200">50 / 200 (Golden Cross)</option>
                <option value="10_100">10 / 100 (Balanced Blend)</option>
              </select>
            </div>

            <div className="form-group">
              <label htmlFor="shortMa">Short MA</label>
              <select id="shortMa" defaultValue="20">
                <option value="5">5 Days (1 Week)</option>
                <option value="10">10 Days (2 Weeks)</option>
                <option value="20">20 Days (1 Month)</option>
                <option value="50">50 Days (2.5 Months)</option>
              </select>
            </div>

            <div className="form-group">
              <label htmlFor="longMa">Long MA</label>
              <select id="longMa" defaultValue="50">
                <option value="20">20 Days (1 Month)</option>
                <option value="50">50 Days (3 Months - US Style)</option>
                <option value="60">60 Days (3 Months - Asia Style)</option>
                <option value="100">100 Days (6 Months)</option>
                <option value="200">200 Days (1 Year - Institutional Baseline)</option>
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
                onChange={(event) => {
                  setStartDate(event.target.value);
                  setActiveDateRange("CUSTOM");
                }}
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
                onChange={(event) => {
                  setEndDate(event.target.value);
                  setActiveDateRange("CUSTOM");
                }}
              />
            </div>

            <div className="form-group quick-range-group">
              <label>Quick Range</label>
              <div className="date-range-buttons" aria-label="Date custom range preset shortcuts">
                {dateQuickRanges.map((range) => (
                  <button
                    className={activeDateRange === range.value ? "active" : ""}
                    disabled={!dateBounds.min || !dateBounds.max}
                    key={range.value}
                    type="button"
                    onClick={() => applyQuickDateRange(range)}
                  >
                    {range.label}
                  </button>
                ))}
              </div>
            </div>

            <button type="submit" disabled={isLoading || !startDate || !endDate}>
              {isLoading ? "Running..." : "Run Backtest"}
            </button>

            <div id="presetDesc" className="preset-desc" hidden></div>
          </form>
        </section>

        {error && <div className="error">{error}</div>}

        <section className="cards">
          {metrics.map((metric) => (
            <MetricCard chartSpec={metricChartSpecs[metric.label]} metric={metric} key={metric.label} />
          ))}
        </section>

        <MovingAverageStrategyPanel />

        <section className="dashboard-grid">
          <section className="panel text-panel plain-panel">
            <h2>Plain Language Explanation</h2>
            {result && (
              <span className={`sample-size-label sample-size-${sampleSizeInterpretation.tone}`}>
                {sampleSizeInterpretation.label}
              </span>
            )}
            <p className="explanation">{sampleSizeCopy}</p>
            {result && (
              <div className="sample-size-note">
                Completed trades used in calculation: <strong>{derivedMetrics.trades.length}</strong>
              </div>
            )}
          </section>

          <CandlestickChart symbol={symbol} />

          <section className="panel text-panel warning-panel">
            <h2>Behavioural Finance Risk Warnings</h2>
            {result && (
              <span className={`sample-size-label warning-label sample-size-${sampleSizeInterpretation.tone}`}>
                {sampleSizeInterpretation.label}
              </span>
            )}
            <div className="warning">
              {result ? (
                <ul>
                  {sampleSizeInterpretation.warnings.map(([title, body]) => (
                    <li key={title}>
                      <strong>{title}</strong> {body}
                    </li>
                  ))}
                </ul>
              ) : (
                "Run a backtest to review behavioural risk warnings for the selected stock and moving average periods."
              )}
            </div>
          </section>
        </section>

        {result && <TradeTable trades={result.trades ?? []} />}
      </main>
    </div>
  );
}

function MetricCard({ chartSpec, metric }) {
  const isTradeActivity = metric.label === "Trade Activity";
  const isWinRate = metric.label === "Win Rate";

  return (
    <article className={`card metric-${metric.tone}${isWinRate ? " win-rate-card" : ""}`}>
      <div className="metric-title">
        <span>{metric.label}</span>
        <span className="metric-menu">⋮</span>
      </div>
      {isTradeActivity && <span className="metric-subtitle">{metric.subtitle}</span>}
      <p>{metric.value}</p>
      {isWinRate && <span className="metric-win-summary">{metric.summary}</span>}
      {isTradeActivity && <span className="metric-value-detail">{metric.valueDetail}</span>}
      {isTradeActivity && <span className="metric-chart-title">{metric.chartTitle}</span>}
      <MetricChart chartSpec={chartSpec} />
      {isTradeActivity && <small>{metric.footer}</small>}
      {!isTradeActivity && (
        <>
          <h3>{metric.detail}</h3>
          <small>{metric.footer}</small>
        </>
      )}
    </article>
  );
}

function MetricChart({ chartSpec }) {
  const canvasRef = useRef(null);
  const chartRef = useRef(null);

  useEffect(() => {
    if (!canvasRef.current || !chartSpec) {
      return undefined;
    }

    if (chartRef.current) {
      chartRef.current.destroy();
      chartRef.current = null;
    }

    const context = canvasRef.current.getContext("2d");
    const centerTextPlugin = {
      id: "centerText",
      afterDraw(chart) {
        if (chartSpec.type !== "doughnut" || !chartSpec.centerText) {
          return;
        }

        const { ctx, chartArea } = chart;
        ctx.save();
        ctx.fillStyle = "#ffffff";
        ctx.font = "900 22px Arial";
        ctx.textAlign = "center";
        ctx.textBaseline = "middle";
        ctx.fillText(chartSpec.centerText, (chartArea.left + chartArea.right) / 2, (chartArea.top + chartArea.bottom) / 2 - 8);
        ctx.fillStyle = "#cbd5e1";
        ctx.font = "800 13px Arial";
        ctx.fillText("Win Rate", (chartArea.left + chartArea.right) / 2, (chartArea.top + chartArea.bottom) / 2 + 18);
        ctx.restore();
      },
    };

    const glowPlugin = {
      id: "metricGlow",
      beforeDatasetDraw(chart) {
        chart.ctx.save();
        chart.ctx.shadowColor = chartSpec.color;
        chart.ctx.shadowBlur = chartSpec.type === "bar" ? 8 : 12;
      },
      afterDatasetDraw(chart) {
        chart.ctx.restore();
      },
    };

    chartRef.current = new Chart(context, {
      type: chartSpec.type,
      data: {
        labels: chartSpec.labels,
        datasets: [
          {
            data: chartSpec.data,
            borderColor: chartSpec.type === "doughnut" ? [chartSpec.color, chartSpec.mutedColor] : chartSpec.color,
            backgroundColor(chartContext) {
              const { chart } = chartContext;
              const { chartArea } = chart;

              if (chartSpec.type === "doughnut") {
                return [chartSpec.color, chartSpec.mutedColor];
              }

              if (chartSpec.type === "bar") {
                return chartSpec.color;
              }

              if (!chartArea) {
                return chartSpec.color;
              }

              const gradient = chart.ctx.createLinearGradient(0, chartArea.top, 0, chartArea.bottom);
              gradient.addColorStop(0, `${chartSpec.color}88`);
              gradient.addColorStop(0.6, `${chartSpec.color}28`);
              gradient.addColorStop(1, `${chartSpec.color}00`);
              return gradient;
            },
            borderWidth: chartSpec.type === "bar" ? 0 : 2,
            borderRadius: chartSpec.type === "bar" ? 4 : 0,
            barPercentage: chartSpec.indexAxis === "y" ? 0.7 : 0.55,
            categoryPercentage: chartSpec.indexAxis === "y" ? 0.76 : 0.82,
            cutout: chartSpec.type === "doughnut" ? "64%" : undefined,
            fill: chartSpec.fill,
            pointRadius: 0,
            pointHoverRadius: 0,
            tension: chartSpec.type === "line" ? 0.35 : 0,
          },
        ],
      },
      options: {
        indexAxis: chartSpec.indexAxis,
        responsive: true,
        maintainAspectRatio: chartSpec.type === "doughnut",
        animation: {
          duration: 800,
          easing: "easeOutQuart",
        },
        plugins: {
          legend: {
            display: false,
          },
          tooltip: {
            enabled: false,
          },
        },
        scales:
          chartSpec.type === "doughnut"
            ? {}
            : {
                x: {
                  display: true,
                  grid: {
                    color: "rgba(148, 163, 184, 0.12)",
                    display: chartSpec.indexAxis === "y" || chartSpec.type === "line",
                  },
                  ticks: {
                    color: "#cbd5e1",
                    callback(value) {
                      if (chartSpec.indexAxis === "y") {
                        return `${value}${chartSpec.axisSuffix ?? ""}`;
                      }

                      return this.getLabelForValue(value);
                    },
                    maxRotation: 0,
                    autoSkip: true,
                    maxTicksLimit: chartSpec.indexAxis === "y" ? 6 : 5,
                    font: {
                      size: 11,
                    },
                  },
                },
                y: {
                  beginAtZero: chartSpec.type === "bar" && chartSpec.indexAxis !== "y",
                  display: true,
                  grid: {
                    color: "rgba(148, 163, 184, 0.14)",
                    drawBorder: false,
                  },
                  max: chartSpec.suggestedMax,
                  ticks: {
                    color: "#cbd5e1",
                    callback(value) {
                      if (chartSpec.indexAxis === "y") {
                        return this.getLabelForValue(value);
                      }

                      return `${value}${chartSpec.axisSuffix ?? ""}`;
                    },
                    font: {
                      size: 11,
                    },
                    maxTicksLimit: 6,
                  },
                },
              },
      },
      plugins: [centerTextPlugin, glowPlugin],
    });

    return () => {
      if (chartRef.current) {
        chartRef.current.destroy();
        chartRef.current = null;
      }
    };
  }, [chartSpec]);

  return (
    <div className={`sparkline ${chartSpec?.type === "doughnut" ? "sparkline-donut" : ""}`} aria-hidden="true">
      <canvas ref={canvasRef}></canvas>
      {chartSpec?.sideLabels && (
        <div className="donut-legend">
          {chartSpec.sideLabels.map(([label, value]) => (
            <span key={label}>
              <i></i>
              {label} {value}
            </span>
          ))}
        </div>
      )}
    </div>
  );
}

function MovingAverageStrategyPanel() {
  return (
    <section className="panel ma-panel">
      <div className="ma-copy">
        <span className="strategy-icon">⌁</span>
        <div>
          <h2>Moving Average Crossover Strategy</h2>
          <p>
            This strategy generates buy signals when the short-term moving average crosses above the long-term moving
            average, and sell signals when it crosses below.
          </p>
          <div className="ma-tip">Short-term MA reacts faster; long-term MA is smoother.</div>
        </div>
      </div>
      <div className="ma-illustration" aria-label="Moving average crossover illustration">
        <div className="ma-chart-toolbar">
          <span>
            <i className="legend-price"></i>
            Price
          </span>
          <span>
            <i className="legend-short"></i>
            Short-term MA
          </span>
          <span>
            <i className="legend-long"></i>
            Long-term MA
          </span>
        </div>
        <svg viewBox="0 0 720 300" role="img">
          <defs>
            <linearGradient id="maGlow" x1="0" x2="0" y1="0" y2="1">
              <stop offset="0%" stopColor="#20e38a" stopOpacity="0.22" />
              <stop offset="100%" stopColor="#20e38a" stopOpacity="0" />
            </linearGradient>
          </defs>
          <path className="ma-grid" d="M36 48H684M36 102H684M36 156H684M36 210H684M36 264H684" />
          <path className="ma-grid faint" d="M96 34V272M198 34V272M300 34V272M402 34V272M504 34V272M606 34V272" />
          <path className="price-fill" d="M42 212L82 198L122 221L162 188L202 182L242 154L282 168L322 118L362 86L402 96L442 76L482 126L522 116L562 152L602 142L642 176L682 158V270H42Z" />
          <path className="price-line" d="M42 212L82 198L122 221L162 188L202 182L242 154L282 168L322 118L362 86L402 96L442 76L482 126L522 116L562 152L602 142L642 176L682 158" />
          <path className="short-line" d="M42 218C104 212 128 204 170 188C214 171 238 152 284 145C326 139 346 101 386 92C430 82 454 100 486 116C526 136 554 136 594 146C634 156 654 164 682 160" />
          <path className="long-line" d="M42 226C118 220 164 205 222 184C282 162 326 142 378 126C426 112 468 112 514 124C574 138 626 154 682 170" />
          <g className="buy-marker">
            <circle cx="250" cy="158" r="11" />
            <path d="M250 142V174M238 154L250 142L262 154" />
            <text x="264" y="150">Buy signal</text>
          </g>
          <g className="sell-marker">
            <circle cx="548" cy="138" r="11" />
            <path d="M548 122V154M536 142L548 154L560 142" />
            <text x="562" y="134">Sell signal</text>
          </g>
        </svg>
      </div>
    </section>
  );
}

function CandlestickChart({ symbol }) {
  const chartContainerRef = useRef(null);
  const chartRef = useRef(null);
  const candleSeriesRef = useRef(null);
  const volumeSeriesRef = useRef(null);
  const [prices, setPrices] = useState([]);
  const [selectedRange, setSelectedRange] = useState("1Y");
  const [hoveredPrice, setHoveredPrice] = useState(null);
  const [chartTooltip, setChartTooltip] = useState(null);
  const [chartError, setChartError] = useState("");

  const visiblePrices = useMemo(() => filterPricesByRange(prices, selectedRange), [prices, selectedRange]);
  const latestPrice = visiblePrices[visiblePrices.length - 1] ?? prices[prices.length - 1] ?? null;
  const displayedPrice = hoveredPrice ?? latestPrice;
  const stockLabel = stocks.find((stock) => stock.value === symbol)?.label ?? `${symbol}, Inc. (${symbol})`;

  useEffect(() => {
    let isMounted = true;

    async function fetchPrices() {
      setChartError("");

      try {
        const response = await fetch(`/api/stocks/${symbol}/prices`);

        if (!response.ok) {
          throw new Error("Could not load price history for this stock.");
        }

        const data = await response.json();

        if (isMounted) {
          setPrices(data);
          setHoveredPrice(null);
          setChartTooltip(null);
        }
      } catch (error) {
        if (isMounted) {
          setChartError(error.message);
          setPrices([]);
          setHoveredPrice(null);
          setChartTooltip(null);
        }
      }
    }

    fetchPrices();

    return () => {
      isMounted = false;
    };
  }, [symbol]);

  useEffect(() => {
    if (!chartContainerRef.current) {
      return undefined;
    }

    const chart = createChart(chartContainerRef.current, {
      autoSize: true,
      height: 560,
      layout: {
        background: { type: ColorType.Solid, color: "#151a24" },
        textColor: "#cbd5e1",
        fontFamily: "Arial, sans-serif",
        attributionLogo: false,
      },
      localization: {
        locale: "en-US",
        dateFormat: "MMM dd, yyyy",
      },
      grid: {
        vertLines: { color: "#2a3342", style: 1 },
        horzLines: { color: "#2f3948" },
      },
      crosshair: {
        mode: CrosshairMode.Normal,
        vertLine: {
          color: "#94a3b8",
          labelBackgroundColor: "#374151",
          style: 2,
        },
        horzLine: {
          color: "#94a3b8",
          labelBackgroundColor: "#374151",
          style: 2,
        },
      },
      rightPriceScale: {
        borderVisible: false,
        entireTextOnly: true,
        minimumWidth: 92,
      },
      timeScale: {
        borderVisible: false,
        timeVisible: true,
        secondsVisible: false,
        rightOffset: 8,
        minimumHeight: 56,
      },
    });

    const candleSeries = chart.addSeries(CandlestickSeries, {
      upColor: "#00897b",
      downColor: "#d32f2f",
      borderUpColor: "#00897b",
      borderDownColor: "#d32f2f",
      wickUpColor: "#00897b",
      wickDownColor: "#d32f2f",
    });

    const volumeSeries = chart.addSeries(HistogramSeries, {
      color: "#d1d5db",
      lastValueVisible: false,
      priceLineVisible: false,
      priceFormat: {
        type: "volume",
      },
      priceScaleId: "",
    });

    chart.priceScale("").applyOptions({
      scaleMargins: {
        top: 0.86,
        bottom: 0.08,
      },
    });

    const handleCrosshairMove = (param) => {
      if (!param.time || !candleSeriesRef.current) {
        setHoveredPrice(null);
        setChartTooltip(null);
        return;
      }

      const candle = param.seriesData.get(candleSeriesRef.current);

      if (!candle) {
        setHoveredPrice(null);
        setChartTooltip(null);
        return;
      }

      const volume = visiblePrices.find((price) => price.date === param.time)?.volume ?? 0;
      const point = param.point ?? { x: 0, y: 0 };
      const chartWidth = chartContainerRef.current?.clientWidth ?? 0;
      const chartHeight = chartContainerRef.current?.clientHeight ?? 0;
      const tooltipWidth = 260;
      const tooltipHeight = 190;
      const x = point.x + tooltipWidth + 28 > chartWidth ? point.x - tooltipWidth - 18 : point.x + 18;
      const y = Math.max(14, Math.min(point.y - 82, chartHeight - tooltipHeight - 16));
      const price = {
        date: param.time,
        open: candle.open,
        high: candle.high,
        low: candle.low,
        close: candle.close,
        volume,
      };

      setHoveredPrice(price);
      setChartTooltip({
        x: Math.max(14, x),
        y,
        price,
      });
    };

    chart.subscribeCrosshairMove(handleCrosshairMove);
    chartRef.current = chart;
    candleSeriesRef.current = candleSeries;
    volumeSeriesRef.current = volumeSeries;

    return () => {
      chart.unsubscribeCrosshairMove(handleCrosshairMove);
      chart.remove();
      chartRef.current = null;
      candleSeriesRef.current = null;
      volumeSeriesRef.current = null;
    };
  }, [visiblePrices]);

  useEffect(() => {
    if (!chartRef.current || !candleSeriesRef.current || !volumeSeriesRef.current) {
      return;
    }

    const candles = visiblePrices.map((price) => ({
      time: price.date,
      open: price.open,
      high: price.high,
      low: price.low,
      close: price.close,
    }));

    const volumes = visiblePrices.map((price) => ({
      time: price.date,
      value: price.volume,
      color: price.close >= price.open ? "rgba(0, 137, 123, 0.22)" : "rgba(211, 47, 47, 0.2)",
    }));

    candleSeriesRef.current.setData(candles);
    volumeSeriesRef.current.setData(volumes);
    chartRef.current.timeScale().fitContent();
    setHoveredPrice(null);
    setChartTooltip(null);
  }, [visiblePrices]);

  return (
    <section className="panel candlestick-panel">
      <div className="candlestick-header">
        <div>
          <h2>{stockLabel}</h2>
          <div className="quote-line">
            <span className="quote-price">{formatFixed(latestPrice?.close)}</span>
          </div>
        </div>

        <div className="range-tabs" aria-label="Chart range">
          {ranges.map((range) => (
            <button
              className={selectedRange === range.value ? "active" : ""}
              key={range.value}
              type="button"
              onClick={() => setSelectedRange(range.value)}
            >
              {range.label}
            </button>
          ))}
        </div>
      </div>

      {displayedPrice && (
        <div className="ohlc-strip">
          <span>Date: {displayedPrice.date}</span>
          <span>Open: {formatFixed(displayedPrice.open)}</span>
          <span>High: {formatFixed(displayedPrice.high)}</span>
          <span>Low: {formatFixed(displayedPrice.low)}</span>
          <span>Close: {formatFixed(displayedPrice.close)}</span>
          <span>Volume: {formatCompactNumber(displayedPrice.volume)}</span>
        </div>
      )}

      {chartError ? (
        <div className="error">{chartError}</div>
      ) : (
        <div className="candlestick-shell">
          <div className="candlestick-chart" ref={chartContainerRef} />
          {chartTooltip && <CandlestickTooltip tooltip={chartTooltip} />}
        </div>
      )}
    </section>
  );
}

function CandlestickTooltip({ tooltip }) {
  const { price } = tooltip;

  return (
    <div className="candlestick-tooltip" style={{ left: `${tooltip.x}px`, top: `${tooltip.y}px` }}>
      <div>
        <span>Date:</span>
        <strong>{formatChartDate(price.date)}</strong>
      </div>
      <div>
        <span>Close:</span>
        <strong>{formatFixed(price.close)}</strong>
      </div>
      <div>
        <span>Open:</span>
        <strong>{formatFixed(price.open)}</strong>
      </div>
      <div>
        <span>High:</span>
        <strong>{formatFixed(price.high)}</strong>
      </div>
      <div>
        <span>Low:</span>
        <strong>{formatFixed(price.low)}</strong>
      </div>
      <div>
        <span>Volume:</span>
        <strong>{formatCompactNumber(price.volume)}</strong>
      </div>
    </div>
  );
}

function Charts({ result }) {
  const metricsCanvasRef = useRef(null);
  const tradeReturnCanvasRef = useRef(null);
  const winLossCanvasRef = useRef(null);

  useEffect(() => {
    const trades = result.trades ?? [];
    const returns = trades.map((trade) => trade.returnPercentage);
    const winningTrades = trades.filter((trade) => trade.returnPercentage > 0).length;
    const losingTrades = trades.filter((trade) => trade.returnPercentage <= 0).length;

    const metricsChart = new Chart(metricsCanvasRef.current, {
      type: "bar",
      data: {
        labels: ["Win Rate", "Average Return", "Volatility", "Max Drawdown"],
        datasets: [
          {
            label: "Percentage (%)",
            data: [result.winRate, result.averageReturn, result.volatility, result.maxDrawdown],
            backgroundColor: ["#2563eb", "#16a34a", "#f97316", "#dc2626"],
          },
        ],
      },
      options: {
        responsive: true,
        plugins: {
          title: {
            display: true,
            text: "Historical Performance Metrics",
          },
          tooltip: {
            callbacks: {
              label: (context) => `${context.raw}%`,
            },
          },
        },
        scales: {
          y: {
            beginAtZero: false,
            title: {
              display: true,
              text: "Percentage (%)",
            },
          },
        },
      },
    });

    const tradeReturnChart = new Chart(tradeReturnCanvasRef.current, {
      type: "bar",
      data: {
        labels: trades.map((_, index) => `Trade ${index + 1}`),
        datasets: [
          {
            label: "Return per Trade (%)",
            data: returns,
            backgroundColor: returns.map((value) => (value >= 0 ? "#16a34a" : "#dc2626")),
          },
        ],
      },
      options: {
        responsive: true,
        plugins: {
          title: {
            display: true,
            text: "Return Percentage for Each Completed Trade",
          },
          tooltip: {
            callbacks: {
              label: (context) => `${formatFixed(context.raw)}%`,
            },
          },
        },
        scales: {
          y: {
            title: {
              display: true,
              text: "Return (%)",
            },
          },
          x: {
            title: {
              display: true,
              text: "Completed Trades",
            },
          },
        },
      },
    });

    const winLossChart = new Chart(winLossCanvasRef.current, {
      type: "doughnut",
      data: {
        labels: ["Winning Trades", "Losing Trades"],
        datasets: [
          {
            data: [winningTrades, losingTrades],
            backgroundColor: ["#16a34a", "#dc2626"],
          },
        ],
      },
      options: {
        responsive: true,
        plugins: {
          title: {
            display: true,
            text: "Winning vs Losing Trades",
          },
          tooltip: {
            callbacks: {
              label: (context) => {
                const total = winningTrades + losingTrades;
                const value = context.raw;
                const percentage = total === 0 ? 0 : ((value / total) * 100).toFixed(2);
                return `${context.label}: ${value} trades (${percentage}%)`;
              },
            },
          },
        },
      },
    });

    return () => {
      metricsChart.destroy();
      tradeReturnChart.destroy();
      winLossChart.destroy();
    };
  }, [result]);

  return (
    <section className="panel">
      <h2>Visual Analysis</h2>

      <div className="chart-grid">
        <div className="chart-box">
          <h3>Performance Metrics</h3>
          <canvas ref={metricsCanvasRef}></canvas>
        </div>

        <div className="chart-box">
          <h3>Trade Return Distribution</h3>
          <canvas ref={tradeReturnCanvasRef}></canvas>
        </div>

        <div className="chart-box">
          <h3>Win / Loss Distribution</h3>
          <canvas ref={winLossCanvasRef}></canvas>
        </div>
      </div>
    </section>
  );
}

function TradeTable({ trades }) {
  return (
    <section className="panel">
      <h2>Trade Details</h2>
      <div className="table-wrap">
        <table>
          <thead>
            <tr>
              <th>Buy Date</th>
              <th>Sell Date</th>
              <th>Buy Price</th>
              <th>Sell Price</th>
              <th>Holding Days</th>
              <th>Return %</th>
            </tr>
          </thead>
          <tbody>
            {trades.map((trade, index) => (
              <tr key={`${trade.buyDate}-${trade.sellDate}-${index}`}>
                <td>{trade.buyDate}</td>
                <td>{trade.sellDate}</td>
                <td>{formatFixed(trade.buyPrice)}</td>
                <td>{formatFixed(trade.sellPrice)}</td>
                <td>{trade.holdingDays}</td>
                <td className={trade.returnPercentage >= 0 ? "trade-return-positive" : "trade-return-negative"}>
                  {formatFixed(trade.returnPercentage)}%
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </section>
  );
}

export default App;
