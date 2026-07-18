export default function PlainLanguagePanel({ completedTrades, result, sampleSizeInterpretation }) {
  const explanation = typeof result?.explanation === "string" ? result.explanation.trim() : "";

  return (
    <section className="panel text-panel plain-panel" aria-labelledby="plain-language-title">
      <header className="explanation-panel-header">
        <h2 id="plain-language-title">Plain Language Explanation</h2>
        {result && sampleSizeInterpretation && (
          <span className={`sample-size-label sample-size-${sampleSizeInterpretation.tone}`}>
            Evidence: {sampleSizeInterpretation.label}
          </span>
        )}
      </header>

      <p className="explanation-panel-intro">Backend-generated interpretation of this historical backtest.</p>

      {explanation ? (
        <p className="explanation">{explanation}</p>
      ) : (
        <div className="panel-data-unavailable" role="status">
          <strong>Explanation not available</strong>
          <span>No plain-language explanation was returned for this result.</span>
        </div>
      )}

      {result && Number.isInteger(completedTrades) && (
        <div className="sample-size-note">
          Completed trades used in calculation: <strong>{completedTrades}</strong>
        </div>
      )}
    </section>
  );
}
