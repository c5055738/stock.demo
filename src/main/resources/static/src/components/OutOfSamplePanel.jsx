import { formatPercentage } from "../utils/formatters.js";

const UNAVAILABLE = "Not available";

function formatMetric(value) {
  return typeof value === "number" && Number.isFinite(value) ? formatPercentage(value) : UNAVAILABLE;
}

function formatCount(value, suffix = "") {
  return Number.isInteger(value) ? `${value}${suffix}` : UNAVAILABLE;
}

function formatDateRange(period) {
  return period?.startDate && period?.endDate ? `${period.startDate} – ${period.endDate}` : UNAVAILABLE;
}

function formatGrade(grade) {
  if (!grade) {
    return UNAVAILABLE;
  }

  return grade
    .toLowerCase()
    .split("_")
    .map((word) => word.charAt(0).toUpperCase() + word.slice(1))
    .join(" ");
}

function unavailableMessage(reason) {
  if (reason === "INSUFFICIENT_IN_SAMPLE_MARKET_DAYS") {
    return "There are not enough In-Sample market days for this fixed moving-average configuration.";
  }

  return "Out-of-Sample analysis is not available for this result.";
}

export default function OutOfSamplePanel({ analysis }) {
  const inSample = analysis?.inSample;
  const outOfSample = analysis?.outOfSample;
  const comparison = analysis?.comparison;
  const hasAnalysis = analysis?.available && inSample?.metrics && outOfSample?.metrics && comparison;

  if (!hasAnalysis) {
    return (
      <article className="panel oos-panel" aria-label="Out-of-Sample Test Period">
        <header className="analysis-panel-heading">
          <h2>Out-of-Sample Test Period</h2>
          <p>Fixed selected parameters evaluated on unseen market data.</p>
        </header>
        <div className="analysis-unavailable" role="status">
          <strong>Insufficient data</strong>
          <span>{unavailableMessage(analysis?.unavailableReason)}</span>
        </div>
      </article>
    );
  }

  const grade = comparison.robustnessGrade;
  const reasons = Array.isArray(comparison.reasons) ? comparison.reasons.filter(Boolean) : [];

  return (
    <article className="panel oos-panel" aria-label="Out-of-Sample Test Period">
      <header className="analysis-panel-heading">
        <h2>Out-of-Sample Test Period</h2>
        <p>Fixed selected parameters evaluated on unseen market data.</p>
      </header>

      <div className="oos-periods">
        <div className="oos-period">
          <span>In-Sample</span>
          <strong>{formatDateRange(inSample)}</strong>
          <small>{formatCount(inSample.marketDayCount, " market days")}</small>
        </div>
        <div className="oos-period">
          <span>Out-of-Sample</span>
          <strong>{formatDateRange(outOfSample)}</strong>
          <small>{formatCount(outOfSample.marketDayCount, " market days")}</small>
        </div>
      </div>

      <dl className="oos-metrics">
        <div>
          <dt>IS Return</dt>
          <dd>{formatMetric(inSample.metrics.grossTotalReturn)}</dd>
        </div>
        <div>
          <dt>OOS Return</dt>
          <dd>{formatMetric(outOfSample.metrics.grossTotalReturn)}</dd>
        </div>
        <div>
          <dt>OOS Win Rate</dt>
          <dd>{formatMetric(outOfSample.metrics.winRate)}</dd>
        </div>
        <div>
          <dt>OOS Max DD</dt>
          <dd>{formatMetric(outOfSample.metrics.maxDrawdown)}</dd>
        </div>
        <div>
          <dt>OOS Volatility</dt>
          <dd>{formatMetric(outOfSample.metrics.volatility)}</dd>
        </div>
        <div>
          <dt>OOS Trades</dt>
          <dd>{formatCount(outOfSample.metrics.numberOfTrades)}</dd>
        </div>
      </dl>

      <div className="oos-comparison">
        <span>Return change</span>
        <strong>{formatMetric(comparison.grossTotalReturnChangePercentagePoints)}</strong>
        {comparison.oosReturnDeclinePercentage !== null
          && comparison.oosReturnDeclinePercentage !== undefined && (
            <small>{formatMetric(comparison.oosReturnDeclinePercentage)} relative decline</small>
        )}
      </div>

      <div className="oos-assessment">
        <span>Robustness indicator</span>
        <strong className={`analysis-status analysis-status-${String(grade).toLowerCase()}`}>
          {formatGrade(grade)}
        </strong>
      </div>

      {reasons.length > 0 && (
        <ul className="analysis-reasons" aria-label="Robustness interpretation">
          {reasons.map((reason) => <li key={reason}>{reason}</li>)}
        </ul>
      )}
    </article>
  );
}
