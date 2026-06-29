import { useEffect, useRef, useState } from "react";
import Chart from "chart.js/auto";

const stocks = [
  { value: "AAPL", label: "Apple (AAPL)" },
  { value: "INTC", label: "Intel (INTC)" },
  { value: "NFLX", label: "Netflix (NFLX)" },
  { value: "NVDA", label: "NVIDIA (NVDA)" },
  { value: "TSLA", label: "Tesla (TSLA)" },
  { value: "TSMC", label: "TSMC (TSMC)" },
];

const emptyMetrics = [
  ["Win Rate", "-"],
  ["Average Return", "-"],
  ["Volatility", "-"],
  ["Maximum Drawdown", "-"],
  ["Number of Trades", "-"],
];

function formatPercentage(value) {
  return value === undefined || value === null ? "-" : `${value}%`;
}

function formatFixed(value, digits = 2) {
  return typeof value === "number" ? value.toFixed(digits) : "-";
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

  const metrics = result
    ? [
        ["Win Rate", formatPercentage(result.winRate)],
        ["Average Return", formatPercentage(result.averageReturn)],
        ["Volatility", formatPercentage(result.volatility)],
        ["Maximum Drawdown", formatPercentage(result.maxDrawdown)],
        ["Number of Trades", result.numberOfTrades],
      ]
    : emptyMetrics;

  return (
    <>
      <header>
        <h1>Explainable Stock Decision-Support System</h1>
        <p>Historical backtesting for retail investors - not a prediction tool.</p>
      </header>

      <main className="container">
        <section className="panel">
          <h2>Run Backtest</h2>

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

        {result && (
          <section className="results-section">
            <div className="cards">
              {metrics.map(([label, value]) => (
                <article className="card" key={label}>
                  <h3>{label}</h3>
                  <p>{value}</p>
                </article>
              ))}
            </div>

            <Charts result={result} />

            <section className="panel">
              <h2>Plain-language Explanation</h2>
              <p className="explanation">{result.explanation}</p>
            </section>

            <section className="panel">
              <h2>Risk and Behavioural Warning</h2>
              <div className="warning">{result.warning}</div>
            </section>

            <TradeTable trades={result.trades ?? []} />
          </section>
        )}
      </main>
    </>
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
