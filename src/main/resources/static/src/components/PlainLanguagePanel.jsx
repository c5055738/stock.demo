export default function PlainLanguagePanel({ completedTrades, result, sampleSizeCopy, sampleSizeInterpretation }) {
  return (
    <section className="panel text-panel plain-panel">
      <h2>Plain Language Explanation</h2>
      {result && (
        <span className={`sample-size-label sample-size-${sampleSizeInterpretation.tone}`}>
          {sampleSizeInterpretation.label}
        </span>
      )}
      <p className="explanation">{sampleSizeCopy}</p>
      {result && (
        <div className="sample-size-note">
          Completed trades used in calculation: <strong>{completedTrades}</strong>
        </div>
      )}
    </section>
  );
}
