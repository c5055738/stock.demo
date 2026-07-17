import MetricChart from "./MetricChart.jsx";

export default function MetricCard({ chartSpec, metric }) {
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
