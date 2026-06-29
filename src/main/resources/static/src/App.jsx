import { useEffect, useMemo, useRef, useState } from "react";
import Chart from "chart.js/auto";
import { CandlestickSeries, ColorType, CrosshairMode, HistogramSeries, createChart } from "lightweight-charts";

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

function App() {
  const [symbol, setSymbol] = useState("AAPL");
  const [shortPeriod, setShortPeriod] = useState(20);
  const [longPeriod, setLongPeriod] = useState(50);
  const [result, setResult] = useState(null);
  const [error, setError] = useState("");
  const [isLoading, setIsLoading] = useState(false);

  async function runBacktest(event) {
    event.preventDefault();
    setError("");

    if (Number(shortPeriod) >= Number(longPeriod)) {
      setError("Short MA Period must be smaller than Long MA Period.");
      return;
    }

    setIsLoading(true);

    try {
      const params = new URLSearchParams({
        shortPeriod: String(shortPeriod),
        longPeriod: String(longPeriod),
      });
      const response = await fetch(`/api/backtest/${symbol}?${params}`);

      if (!response.ok) {
        throw new Error("Backend returned an error. Please check your CSV file or parameters.");
      }

      setResult(await response.json());
    } catch (fetchError) {
      setError(fetchError.message);
    } finally {
      setIsLoading(false);
    }
  }

  const selectedStock = stocks.find((stock) => stock.value === symbol) ?? stocks[0];
  const metrics = [
    {
      label: "Number of Trades",
      value: result?.numberOfTrades ?? "-",
      detail: "Total executed trades",
      footer: "Total completed signals",
      tone: "neutral",
    },
    {
      label: "Win Rate",
      value: result ? formatPercentage(result.winRate) : "-",
      detail: "Historical positive trades",
      footer: "Behavioural Check: Avoid overconfidence bias",
      tone: "green",
    },
    {
      label: "Average Return",
      value: result ? formatPercentage(result.averageReturn) : "-",
      detail: "Average trade performance",
      footer: "Mean return per trade",
      tone: "green",
    },
    {
      label: "Volatility",
      value: result ? formatPercentage(result.volatility) : "-",
      detail: "Historical price volatility",
      footer: "Greater number = bigger swings",
      tone: "yellow",
    },
    {
      label: "Maximum Drawdown",
      value: result ? formatPercentage(result.maxDrawdown) : "-",
      detail: "Historical peak-to-trough decline",
      footer: "Risk Warning: Large potential loss",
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
              <label htmlFor="shortPeriod">Short MA Period</label>
              <input
                id="shortPeriod"
                min="1"
                type="number"
                value={shortPeriod}
                onChange={(event) => setShortPeriod(event.target.value)}
              />
            </div>

            <div className="form-group">
              <label htmlFor="longPeriod">Long MA Period</label>
              <input
                id="longPeriod"
                min="1"
                type="number"
                value={longPeriod}
                onChange={(event) => setLongPeriod(event.target.value)}
              />
            </div>

            <button type="submit" disabled={isLoading}>
              {isLoading ? "Running..." : "Run Backtest"}
            </button>
          </form>
        </section>

        {error && <div className="error">{error}</div>}

        <section className="cards">
          {metrics.map((metric) => (
            <MetricCard metric={metric} key={metric.label} />
          ))}
        </section>

        <section className="dashboard-grid">
          <section className="panel text-panel">
            <h2>Plain Language Explanation</h2>
            <p className="explanation">
              {result?.explanation ??
                "Run a backtest to generate a plain-language explanation of the moving average strategy results."}
            </p>
          </section>

          <CandlestickChart symbol={symbol} />

          <section className="panel text-panel">
            <h2>Behavioural Finance Risk Warnings</h2>
            <div className="warning">
              {result?.warning ??
                "Run a backtest to review behavioural risk warnings for the selected stock and moving average periods."}
            </div>
          </section>
        </section>

        {result && <TradeTable trades={result.trades ?? []} />}
      </main>
    </div>
  );
}

function MetricCard({ metric }) {
  return (
    <article className={`card metric-${metric.tone}`}>
      <div className="metric-title">
        <span>{metric.label}</span>
        <span className="metric-menu">⋮</span>
      </div>
      <p>{metric.value}</p>
      <div className="sparkline" aria-hidden="true">
        <span></span>
      </div>
      <h3>{metric.detail}</h3>
      <small>{metric.footer}</small>
    </article>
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
                <td>{formatFixed(trade.returnPercentage)}%</td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </section>
  );
}

export default App;
