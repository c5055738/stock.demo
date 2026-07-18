import BenchmarkComparisonPanel from "./BenchmarkComparisonPanel.jsx";
import MovingAverageStrategyPanel from "./MovingAverageStrategyPanel.jsx";
import OutOfSamplePanel from "./OutOfSamplePanel.jsx";

export default function StrategyAnalysisSection({ result }) {
  return (
    <section className="strategy-analysis-grid" aria-label="Strategy performance analysis">
      <MovingAverageStrategyPanel result={result} />
      <OutOfSamplePanel analysis={result?.outOfSampleAnalysis} />
      <BenchmarkComparisonPanel
        comparison={result?.benchmarkComparison}
        costAnalysis={result?.costAnalysis}
      />
    </section>
  );
}
