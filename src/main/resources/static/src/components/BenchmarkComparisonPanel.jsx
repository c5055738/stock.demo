import { formatPercentage } from "../utils/formatters.js";

const UNAVAILABLE = "Not available";
const BENCHMARK_LABELS = Object.freeze({
  BUY_AND_HOLD: "Buy & Hold",
});

function formatMetric(value) {
  return typeof value === "number" && Number.isFinite(value) ? formatPercentage(value) : UNAVAILABLE;
}

function formatCount(value) {
  return Number.isInteger(value) ? String(value) : UNAVAILABLE;
}

function formatDateRange(startDate, endDate) {
  return startDate && endDate ? `${startDate} – ${endDate}` : UNAVAILABLE;
}

function formatBenchmarkLabel(type) {
  if (!type) {
    return UNAVAILABLE;
  }

  return BENCHMARK_LABELS[type] ?? type.split("_").map((word) => (
    word.charAt(0) + word.slice(1).toLowerCase()
  )).join(" ");
}

function formatOutcome(outcome) {
  if (!outcome) {
    return UNAVAILABLE;
  }

  return outcome.charAt(0) + outcome.slice(1).toLowerCase();
}

function outcomeInterpretation(outcome) {
  if (outcome === "OUTPERFORMED") {
    return "The strategy outperformed the benchmark after estimated costs.";
  }
  if (outcome === "UNDERPERFORMED") {
    return "The strategy underperformed the benchmark after estimated costs.";
  }
  if (outcome === "EQUAL") {
    return "The strategy matched the benchmark after estimated costs.";
  }

  return "A net comparison outcome is not available.";
}

export default function BenchmarkComparisonPanel({ comparison, costAnalysis }) {
  if (!comparison) {
    return (
      <article className="panel benchmark-comparison-panel" aria-label="Benchmark Comparison">
        <header className="analysis-panel-heading">
          <h2>Benchmark Comparison</h2>
          <p>Strategy performance compared with the selected market benchmark.</p>
        </header>
        <div className="analysis-unavailable" role="status">
          <strong>Not available</strong>
          <span>Benchmark data is not available for this result.</span>
        </div>
      </article>
    );
  }

  const benchmarkLabel = formatBenchmarkLabel(comparison.benchmarkType);
  const netOutcome = comparison.netComparisonOutcome;
  const grossOutcome = comparison.grossComparisonOutcome;

  return (
    <article className="panel benchmark-comparison-panel" aria-label="Benchmark Comparison">
      <header className="analysis-panel-heading benchmark-heading">
        <h2>Benchmark Comparison</h2>
        <p>{benchmarkLabel} · {formatDateRange(comparison.startDate, comparison.endDate)}</p>
      </header>

      <div className="benchmark-result-grid">
        <section aria-label="Strategy returns">
          <h3>Strategy</h3>
          <span>Gross return</span>
          <strong>{formatMetric(comparison.strategyGrossTotalReturn)}</strong>
          <span>Net return</span>
          <strong>{formatMetric(comparison.strategyNetTotalReturn)}</strong>
        </section>
        <section aria-label={`${benchmarkLabel} returns`}>
          <h3>{benchmarkLabel}</h3>
          <span>Gross return</span>
          <strong>{formatMetric(comparison.benchmarkGrossTotalReturn)}</strong>
          <span>Net return</span>
          <strong>{formatMetric(comparison.benchmarkNetTotalReturn)}</strong>
        </section>
      </div>

      <dl className="benchmark-differences">
        <div>
          <dt>Gross difference</dt>
          <dd>{formatMetric(comparison.grossExcessReturnPercentagePoints)}</dd>
        </div>
        <div>
          <dt>Net difference</dt>
          <dd>{formatMetric(comparison.netExcessReturnPercentagePoints)}</dd>
        </div>
      </dl>

      <div className="benchmark-outcomes">
        <div>
          <span>Gross outcome</span>
          <strong className={`analysis-status analysis-status-${String(grossOutcome).toLowerCase()}`}>
            {formatOutcome(grossOutcome)}
          </strong>
        </div>
        <div>
          <span>Net outcome</span>
          <strong className={`analysis-status analysis-status-${String(netOutcome).toLowerCase()}`}>
            {formatOutcome(netOutcome)}
          </strong>
        </div>
      </div>

      {costAnalysis && (
        <p className="benchmark-cost-note">
          Estimated costs: {formatCount(costAnalysis.commissionBpsPerSide)} bps commission and{" "}
          {formatCount(costAnalysis.slippageBpsPerSide)} bps slippage per side. Strategy return reduction:{" "}
          {formatMetric(costAnalysis.returnReductionPercentagePoints)}.
        </p>
      )}

      <p className="benchmark-interpretation">
        {outcomeInterpretation(netOutcome)} Historical relative performance does not predict future results.
      </p>
    </article>
  );
}
