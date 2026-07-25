import {
  formatAnalysisPercentage,
  formatCompactNumber,
  formatPercentagePoints,
} from "../utils/formatters.js";
import {
  formatAssessmentReason,
  GRADE_PRESENTATION,
} from "../utils/parameterRobustnessPresentation.js";

function AvailableResult({ result }) {
  const historicalReference = result.historicalReference ?? null;
  const gradePresentation = GRADE_PRESENTATION[result.stabilityGrade] ?? null;

  return (
    <div className="historical-robustness-result">
      <dl className="historical-robustness-grid">
        <div className="historical-robustness-reference">
          <dt>Historical reference</dt>
          <dd>
            {historicalReference
              ? `Short ${historicalReference.shortPeriod} / Long ${historicalReference.longPeriod}`
              : "—"}
          </dd>
        </div>
        <div>
          <dt>IS Return</dt>
          <dd>{formatAnalysisPercentage(historicalReference?.inSampleGrossTotalReturn)}</dd>
        </div>
        <div>
          <dt>OOS Return</dt>
          <dd>{formatAnalysisPercentage(historicalReference?.outOfSampleGrossTotalReturn)}</dd>
        </div>
        <div>
          <dt>Performance change</dt>
          <dd>{formatPercentagePoints(historicalReference?.grossTotalReturnChangePercentagePoints)}</dd>
        </div>
        <div>
          <dt>Historical consistency</dt>
          <dd
            className={`parameter-stability-badge${gradePresentation ? ` ${gradePresentation.className}` : ""}`}
          >
            {gradePresentation?.label ?? "—"}
          </dd>
        </div>
      </dl>
      <p className="historical-robustness-method">
        Based on {formatCompactNumber(result.testedCombinations)} historical moving-average combinations.
      </p>
    </div>
  );
}

export default function HistoricalRobustnessCheck({ error, isLoading, onRun, result }) {
  let content;

  if (error) {
    content = (
      <div className="historical-analysis-state historical-analysis-error" role="alert">
        <strong>Parameter robustness analysis could not be completed.</strong>
        <span>{error}</span>
        <button className="robustness-check-button" type="button" onClick={onRun}>Run Robustness Check</button>
      </div>
    );
  } else if (isLoading) {
    content = (
      <div className="historical-analysis-state historical-analysis-loading" role="status" aria-live="polite">
        <span>Analysing historical parameter robustness...</span>
        <button className="robustness-check-button" type="button" disabled>Analysing...</button>
      </div>
    );
  } else if (result?.available === false) {
    content = (
      <div className="historical-analysis-unavailable">
        <div className="analysis-unavailable" role="status">
          <strong>Historical parameter evidence is unavailable</strong>
          <span>{formatAssessmentReason(result.unavailableReason) || "Not available."}</span>
        </div>
      </div>
    );
  } else if (result?.available === true) {
    content = <AvailableResult result={result} />;
  } else {
    content = (
      <div className="historical-robustness-initial">
        <p>
          Check whether historically strong moving-average settings remain consistent on later, unseen data.
        </p>
        <button className="robustness-check-button" type="button" onClick={onRun}>
          Run Robustness Check
        </button>
      </div>
    );
  }

  return (
    <section
      className="historical-robustness-check"
      aria-busy={isLoading}
      aria-labelledby="historical-robustness-check-title"
    >
      <header>
        <h3 id="historical-robustness-check-title">Historical Robustness Check</h3>
      </header>
      {content}
    </section>
  );
}
