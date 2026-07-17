export const STOCKS = [
  { value: "AAPL", label: "Apple, Inc. (AAPL)" },
  { value: "INTC", label: "Intel, Inc. (INTC)" },
  { value: "NFLX", label: "Netflix, Inc. (NFLX)" },
  { value: "NVDA", label: "NVIDIA, Inc. (NVDA)" },
  { value: "TSLA", label: "Tesla, Inc. (TSLA)" },
  { value: "TSMC", label: "TSMC, Inc. (TSMC)" },
];

export const CHART_RANGES = [
  { value: "1D", label: "1D" },
  { value: "5D", label: "5D" },
  { value: "1M", label: "1M" },
  { value: "6M", label: "6M" },
  { value: "1Y", label: "1Y" },
  { value: "5Y", label: "5Y" },
  { value: "MAX", label: "Max" },
];

export const STRATEGY_PRESETS = [
  { value: "custom", label: "Manual (Custom Setup)" },
  { value: "5_20", label: "5 / 20 (Aggressive Momentum)" },
  { value: "20_50", label: "20 / 50 (Standard Swing)" },
  { value: "50_200", label: "50 / 200 (Golden Cross)" },
  { value: "10_100", label: "10 / 100 (Balanced Blend)" },
];

export const STRATEGY_PRESET_DESCRIPTIONS = {
  "5_20":
    "Best for short-term trading and capturing quick momentum. High trading frequency allows it to catch sudden price spikes, but it is highly susceptible to market noise and false breakouts (whipsaws).",
  "20_50":
    "The top choice for retail investors and mid-term swing trading. Ideal for capturing large price swings in volatile stocks like Tesla or Meta, effectively filtering out short-term daily fluctuations.",
  "50_200":
    "Known as the 'Golden Cross', a key long-term indicator for institutions. Perfect for long-term passive investors. It excels at completely avoiding historic market crashes (e.g., the 2000 Dot-com bubble), though it responds slower to trend changes.",
  "10_100":
    "Designed for steady mid-to-long term portfolio allocation. It balances short-term sensitivity with reliable long-term downside protection.",
};

export const STRATEGY_PRESET_VALUES = {
  "5_20": { shortMa: 5, longMa: 20 },
  "20_50": { shortMa: 20, longMa: 50 },
  "50_200": { shortMa: 50, longMa: 200 },
  "10_100": { shortMa: 10, longMa: 100 },
};

export const SHORT_MA_OPTIONS = [
  { value: 5, label: "5 Days (1 Week)" },
  { value: 10, label: "10 Days (2 Weeks)" },
  { value: 20, label: "20 Days (1 Month)" },
  { value: 50, label: "50 Days (2.5 Months)" },
];

export const LONG_MA_OPTIONS = [
  { value: 20, label: "20 Days (1 Month)" },
  { value: 50, label: "50 Days (3 Months - US Style)" },
  { value: 60, label: "60 Days (3 Months - Asia Style)" },
  { value: 100, label: "100 Days (6 Months)" },
  { value: 200, label: "200 Days (1 Year - Institutional Baseline)" },
];

export const DATE_QUICK_RANGES = [
  { value: "1Y", label: "1Y", years: 1 },
  { value: "3Y", label: "3Y", years: 3 },
  { value: "5Y", label: "5Y", years: 5 },
  { value: "MAX", label: "Max", years: null },
];

export const DEFAULT_DASHBOARD_STATE = {
  symbol: "AAPL",
  preset: "custom",
  shortPeriod: 20,
  longPeriod: 50,
  dateRange: "MAX",
  chartRange: "1Y",
};
