import MovingAverageStrategyPanel from "./MovingAverageStrategyPanel.jsx";
import OutOfSampleExplanationPanel from "./OutOfSampleExplanationPanel.jsx";
import OutOfSamplePanel from "./OutOfSamplePanel.jsx";

export default function StrategyAnalysisSection({
  onRunRobustnessCheck,
  result,
  robustnessError,
  robustnessIsLoading,
  robustnessResult,
}) {
  return (
    <section className="strategy-analysis-grid" aria-label="Strategy performance analysis">
      <MovingAverageStrategyPanel result={result} />
      <OutOfSamplePanel
        analysis={result?.outOfSampleAnalysis}
        onRunRobustnessCheck={onRunRobustnessCheck}
        robustnessError={robustnessError}
        robustnessIsLoading={robustnessIsLoading}
        robustnessResult={robustnessResult}
      />
      <OutOfSampleExplanationPanel
        analysis={result?.outOfSampleAnalysis}
        robustnessResult={robustnessResult}
      />
    </section>
  );
}
