import { subtractRange } from "./dateUtils.js";
import { formatMiniChartDate } from "./formatters.js";
import {
  getAverageReturnByPeriod,
  getDrawdownSeries,
  getRollingVolatilitySeries,
  getTradeMetrics,
  groupTradesByMonth,
} from "./metricUtils.js";

export function filterPricesByRange(prices, range) {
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

export function createMetricChartSpecs(backtestData) {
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

export function createCandlestickData(prices) {
  return prices.map((price) => ({
    time: price.date,
    open: price.open,
    high: price.high,
    low: price.low,
    close: price.close,
  }));
}

export function createVolumeData(prices) {
  return prices.map((price) => ({
    time: price.date,
    value: price.volume,
    color: price.close >= price.open ? "rgba(0, 137, 123, 0.22)" : "rgba(211, 47, 47, 0.2)",
  }));
}
