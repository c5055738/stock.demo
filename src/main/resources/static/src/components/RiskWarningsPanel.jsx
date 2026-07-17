export default function RiskWarningsPanel({ result, sampleSizeInterpretation }) {
  return (
    <section className="panel text-panel warning-panel">
      <h2>Behavioural Finance Risk Warnings</h2>
      {result && (
        <span className={`sample-size-label warning-label sample-size-${sampleSizeInterpretation.tone}`}>
          {sampleSizeInterpretation.label}
        </span>
      )}
      <div className="warning">
        {result ? (
          <ul>
            {sampleSizeInterpretation.warnings.map(([title, body]) => (
              <li key={title}>
                <strong>{title}</strong> {body}
              </li>
            ))}
          </ul>
        ) : (
          "Run a backtest to review behavioural risk warnings for the selected stock and moving average periods."
        )}
      </div>
    </section>
  );
}
