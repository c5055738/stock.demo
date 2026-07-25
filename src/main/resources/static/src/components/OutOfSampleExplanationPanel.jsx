import {
  EVIDENCE_DISCLAIMER,
  formatAssessmentReason,
} from "../utils/parameterRobustnessPresentation.js";

const OOS_DISCLAIMER =
  "Historical Out-of-Sample evidence supports interpretation of past strategy behaviour; it does not predict future returns.";

function formatGrade(grade) {
  if (!grade) {
    return "Not available";
  }

  return grade
    .toLowerCase()
    .split("_")
    .map((word) => word.charAt(0).toUpperCase() + word.slice(1))
    .join(" ");
}

function manualOosUnavailableMessage(reason) {
  if (reason === "INSUFFICIENT_IN_SAMPLE_MARKET_DAYS") {
    return "There are not enough In-Sample market days for this fixed moving-average configuration.";
  }

  return "Out-of-Sample analysis is not available for this result.";
}

export default function OutOfSampleExplanationPanel({ analysis, robustnessResult }) {
  const comparison = analysis?.comparison;
  const reasons = Array.isArray(comparison?.reasons) ? comparison.reasons.filter(Boolean) : [];
  const hasManualAnalysis = analysis?.available && comparison;
  const hasRobustnessAssessment =
    robustnessResult?.available === true
    && typeof robustnessResult.assessmentReason === "string"
    && robustnessResult.assessmentReason.trim();

  return (
    <article className="panel oos-explanation-panel" aria-labelledby="oos-explanation-title">
      <header className="analysis-panel-heading">
        <h2 id="oos-explanation-title">Out-of-Sample Explanation</h2>
        <p>Plain-language interpretation of the adjacent Out-of-Sample evidence.</p>
      </header>

      <section className="oos-explanation-section" aria-labelledby="oos-meaning-title">
        <h3 id="oos-meaning-title">What this means</h3>
        <p>
          Out-of-Sample results show how the selected strategy performed on a later period that was not used for the
          earlier historical evaluation.
        </p>
        {hasManualAnalysis ? (
          <>
            <p>
              The selected strategy&apos;s historical robustness indicator is{" "}
              <strong>{formatGrade(comparison.robustnessGrade)}</strong>.
            </p>
            {reasons.length > 0 && (
              <ul aria-label="Out-of-Sample interpretation">
                {reasons.map((reason) => <li key={reason}>{reason}</li>)}
              </ul>
            )}
          </>
        ) : (
          <p>{manualOosUnavailableMessage(analysis?.unavailableReason)}</p>
        )}
      </section>

      {hasRobustnessAssessment && (
        <section className="oos-explanation-section" aria-labelledby="robustness-grade-explanation-title">
          <h3 id="robustness-grade-explanation-title">Why this grade</h3>
          <p>{formatAssessmentReason(robustnessResult.assessmentReason)}</p>
          <p className="oos-stability-disclaimer">{EVIDENCE_DISCLAIMER}</p>
        </section>
      )}

      <p className="oos-explanation-disclaimer">{OOS_DISCLAIMER}</p>
    </article>
  );
}
