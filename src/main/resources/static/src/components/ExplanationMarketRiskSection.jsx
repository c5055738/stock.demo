import CandlestickChart from "./CandlestickChart.jsx";
import PlainLanguagePanel from "./PlainLanguagePanel.jsx";
import RiskWarningsPanel from "./RiskWarningsPanel.jsx";

export default function ExplanationMarketRiskSection({
  completedTrades,
  priceError,
  prices,
  result,
  sampleSizeInterpretation,
  symbol,
}) {
  return (
    <section className="explanation-market-risk-grid" aria-label="Explanation, market chart, and risk warnings">
      <PlainLanguagePanel
        completedTrades={completedTrades}
        result={result}
        sampleSizeInterpretation={sampleSizeInterpretation}
      />
      <CandlestickChart priceError={priceError} prices={prices} symbol={symbol} />
      <RiskWarningsPanel result={result} />
    </section>
  );
}
