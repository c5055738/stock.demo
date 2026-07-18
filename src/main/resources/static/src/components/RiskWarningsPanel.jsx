export default function RiskWarningsPanel({ result }) {
  const warning = typeof result?.warning === "string" ? result.warning.trim() : "";

  return (
    <section className="panel text-panel warning-panel" aria-labelledby="risk-warning-title">
      <header className="risk-warning-header">
        <h2 id="risk-warning-title">Behavioural Finance Risk Warnings</h2>
      </header>

      <p className="warning-panel-intro">Decision-support caution generated for this historical result.</p>

      {warning ? (
        <div className="warning">
          <strong>Historical interpretation warning</strong>
          <p>{warning}</p>
        </div>
      ) : (
        <div className="panel-data-unavailable" role="status">
          <strong>Warning not available</strong>
          <span>No behavioural warning was returned. This should not be interpreted as an absence of investment risk.</span>
        </div>
      )}

      <p className="warning-panel-reminder">
        Historical information supports review and education; it does not remove uncertainty or predict future results.
      </p>
    </section>
  );
}
