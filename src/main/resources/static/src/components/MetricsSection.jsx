import MetricCard from "./MetricCard.jsx";

export default function MetricsSection({ chartSpecs, metrics }) {
  return (
    <section className="cards headline-metrics" aria-label="Headline backtest metrics">
      {metrics.map((metric) => (
        <MetricCard chartSpec={chartSpecs[metric.label]} metric={metric} key={metric.label} />
      ))}
    </section>
  );
}
