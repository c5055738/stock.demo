import MetricChart from "./MetricChart.jsx";

export default function MetricCard({ chartSpec, metric }) {
  const isTradeActivity = metric.label === "Trade Activity";
  const isWinRate = metric.label === "Win Rate";
  const titleId = `metric-${metric.label.toLowerCase().replaceAll(" ", "-")}-title`;

  return (
    <article
      aria-labelledby={titleId}
      className={`card headline-metric-card metric-${metric.tone}${isWinRate ? " win-rate-card" : ""}`}
    >
      <h3 className="metric-title" id={titleId}>{metric.label}</h3>
      {isTradeActivity && <span className="metric-subtitle">{metric.subtitle}</span>}
      <p className="metric-value">{metric.value}</p>
      {isWinRate && <span className="metric-win-summary">{metric.summary}</span>}
      {isTradeActivity && <span className="metric-value-detail">{metric.valueDetail}</span>}
      {isTradeActivity && <span className="metric-chart-title">{metric.chartTitle}</span>}
      {!isTradeActivity && !isWinRate && <span className="metric-detail">{metric.detail}</span>}
      <MetricChart chartSpec={chartSpec} />
      {isWinRate && <span className="metric-detail">{metric.detail}</span>}
      <small className="metric-footer">{metric.footer}</small>
    </article>
  );
}
