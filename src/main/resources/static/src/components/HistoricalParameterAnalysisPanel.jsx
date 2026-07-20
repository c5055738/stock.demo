import {
  formatAnalysisPercentage,
  formatCompactNumber,
  formatPercentagePoints,
} from "../utils/formatters.js";

const GRADE_PRESENTATION = {
  MORE_STABLE: {
    label: "More Stable",
    className: "parameter-stability-badge--more-stable",
  },
  MIXED: {
    label: "Mixed",
    className: "parameter-stability-badge--mixed",
  },
  FRAGILE: {
    label: "Fragile",
    className: "parameter-stability-badge--fragile",
  },
  INSUFFICIENT: {
    label: "Insufficient Evidence",
    className: "parameter-stability-badge--insufficient",
  },
};

const EVIDENCE_DISCLAIMER =
  "This grade describes historical parameter evidence stability, not future returns or overall investment risk.";

const ASSESSMENT_REASON_PRESENTATION = {
  NON_FINITE_ASSESSMENT_EVIDENCE:
    "Some assessment evidence was not finite, so the stability grade could not be evaluated reliably.",
  NON_POSITIVE_IN_SAMPLE_GROSS_RETURN:
    "The top-ranked historical combination did not produce a positive In-Sample gross total return, so the stability evidence is insufficient.",
  INSUFFICIENT_OUT_OF_SAMPLE_TRADES:
    "The top-ranked historical combination produced fewer than six completed trades in the Out-of-Sample period, so the stability evidence is insufficient.",
  PERFORMANCE_RETENTION_UNAVAILABLE:
    "Performance retention could not be calculated from the available In-Sample and Out-of-Sample evidence.",
  INSUFFICIENT_ELIGIBLE_NEIGHBORS:
    "Too few eligible nearby parameter combinations were available to assess neighborhood stability reliably.",
  SIMILAR_NEIGHBOR_PERCENTAGE_UNAVAILABLE:
    "The proportion of similar-performing nearby parameter combinations could not be calculated.",
  HOTSPOT_ASSESSMENT_UNAVAILABLE:
    "The available neighborhood evidence was insufficient to determine whether the result is an isolated hotspot.",
  ISOLATED_HOTSPOT:
    "The top-ranked historical combination appears isolated from nearby parameter combinations, indicating fragile parameter evidence.",
  NON_POSITIVE_OUT_OF_SAMPLE_GROSS_RETURN:
    "The top-ranked historical combination did not produce a positive Out-of-Sample gross total return.",
  LOW_PERFORMANCE_RETENTION:
    "Out-of-Sample performance retained only a low proportion of the In-Sample gross total return.",
  LOW_SIMILAR_NEIGHBOR_PERCENTAGE:
    "Only a low proportion of eligible nearby parameter combinations showed similar historical performance.",
  CONSISTENT_HISTORICAL_STABILITY_EVIDENCE:
    "The Out-of-Sample and nearby-parameter evidence was comparatively consistent with the In-Sample result.",
  MIXED_HISTORICAL_STABILITY_EVIDENCE:
    "Historical performance across time periods and nearby parameter combinations produced mixed stability evidence.",
};

function formatPeriod(startDate, endDate) {
  return startDate && endDate ? `${startDate} – ${endDate}` : "—";
}

function formatBooleanEvidence(value) {
  return typeof value === "boolean" ? (value ? "Yes" : "No") : "—";
}

function formatAssessmentReason(reason) {
  if (typeof reason !== "string" || !reason.trim()) {
    return "";
  }

  if (ASSESSMENT_REASON_PRESENTATION[reason]) {
    return ASSESSMENT_REASON_PRESENTATION[reason];
  }

  if (/^[A-Z0-9_]+$/.test(reason)) {
    const readableReason = reason.toLowerCase().replaceAll("_", " ");
    return `${readableReason.charAt(0).toUpperCase()}${readableReason.slice(1)}.`;
  }

  return reason;
}

function AvailableAnalysis({ result }) {
  const topCandidates = Array.isArray(result.topCandidates) ? result.topCandidates : [];
  const topCandidate = topCandidates[0] ?? null;
  const gradePresentation = GRADE_PRESENTATION[result.stabilityGrade] ?? null;
  const hasSupportingEvidence = topCandidates.length > 0 || result.neighborhood != null;

  return (
    <div className="historical-analysis-content">
      <div className="historical-analysis-primary-grid">
        <div className="historical-analysis-primary-item">
          <span>Tested combinations</span>
          <strong>{formatCompactNumber(result.testedCombinations)}</strong>
        </div>
        <div className="historical-analysis-primary-item historical-analysis-combination">
          <span>Top-ranked historical combination</span>
          <strong>{topCandidate ? `Short ${topCandidate.shortPeriod} / Long ${topCandidate.longPeriod}` : "—"}</strong>
        </div>
        <div className="historical-analysis-primary-item">
          <span>In-Sample Gross Total Return</span>
          <strong>{formatAnalysisPercentage(topCandidate?.inSampleGrossTotalReturn)}</strong>
        </div>
        <div className="historical-analysis-primary-item">
          <span>Out-of-Sample Gross Total Return</span>
          <strong>{formatAnalysisPercentage(topCandidate?.outOfSampleGrossTotalReturn)}</strong>
        </div>
        <div className="historical-analysis-primary-item">
          <span>Performance change</span>
          <strong>{formatPercentagePoints(topCandidate?.grossTotalReturnChangePercentagePoints)}</strong>
        </div>
        <div className="historical-analysis-primary-item">
          <span>Parameter stability</span>
          <strong
            className={`parameter-stability-badge${gradePresentation ? ` ${gradePresentation.className}` : ""}`}
          >
            {gradePresentation?.label ?? "—"}
          </strong>
        </div>
      </div>

      <div className="historical-analysis-periods">
        <div>
          <span>In-Sample period</span>
          <strong>{formatPeriod(result.inSampleStartDate, result.inSampleEndDate)}</strong>
        </div>
        <div>
          <span>Out-of-Sample period</span>
          <strong>{formatPeriod(result.outOfSampleStartDate, result.outOfSampleEndDate)}</strong>
        </div>
      </div>

      {typeof result.assessmentReason === "string" && result.assessmentReason.trim() && (
        <div className="historical-analysis-assessment">
          <strong>Why this grade</strong>
          <span>{formatAssessmentReason(result.assessmentReason)}</span>
        </div>
      )}
      <p className="historical-analysis-disclaimer">{EVIDENCE_DISCLAIMER}</p>

      {hasSupportingEvidence && (
        <details className="historical-analysis-details">
          <summary>View supporting evidence</summary>
          <div className="historical-analysis-evidence">
            {topCandidates.length > 0 && (
              <section aria-labelledby="historical-combinations-title">
                <h3 id="historical-combinations-title">Top historical combinations</h3>
                <div className="historical-analysis-table-wrap">
                  <table className="historical-analysis-table">
                    <thead>
                      <tr>
                        <th scope="col">Rank</th>
                        <th scope="col">Historical combination</th>
                        <th scope="col">IS trades</th>
                        <th scope="col">IS return</th>
                        <th scope="col">OOS trades</th>
                        <th scope="col">OOS return</th>
                        <th scope="col">Change</th>
                        <th scope="col">Retention</th>
                      </tr>
                    </thead>
                    <tbody>
                      {topCandidates.slice(0, 5).map((candidate) => (
                        <tr key={`${candidate.rank}-${candidate.shortPeriod}-${candidate.longPeriod}`}>
                          <td>{formatCompactNumber(candidate.rank)}</td>
                          <td>{`Short ${candidate.shortPeriod} / Long ${candidate.longPeriod}`}</td>
                          <td>{formatCompactNumber(candidate.inSampleCompletedTrades)}</td>
                          <td>{formatAnalysisPercentage(candidate.inSampleGrossTotalReturn)}</td>
                          <td>{formatCompactNumber(candidate.outOfSampleCompletedTrades)}</td>
                          <td>{formatAnalysisPercentage(candidate.outOfSampleGrossTotalReturn)}</td>
                          <td>{formatPercentagePoints(candidate.grossTotalReturnChangePercentagePoints)}</td>
                          <td>
                            <span>{formatAnalysisPercentage(candidate.performanceRetentionPercentage)}</span>
                            {!Number.isFinite(candidate.performanceRetentionPercentage) &&
                              candidate.retentionUnavailableReason && (
                                <small className="historical-analysis-retention-reason">
                                  {candidate.retentionUnavailableReason}
                                </small>
                              )}
                          </td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              </section>
            )}

            {result.neighborhood != null && (
              <section aria-labelledby="neighborhood-evidence-title">
                <h3 id="neighborhood-evidence-title">Rank 1 neighborhood evidence</h3>
                <dl className="historical-analysis-neighborhood-grid">
                  <div>
                    <dt>Eligible neighbors</dt>
                    <dd>{formatCompactNumber(result.neighborhood.eligibleNeighborCount)}</dd>
                  </div>
                  <div>
                    <dt>Similar-neighbor percentage</dt>
                    <dd>{formatAnalysisPercentage(result.neighborhood.similarNeighborPercentage)}</dd>
                  </div>
                  <div>
                    <dt>Isolated hotspot</dt>
                    <dd>{formatBooleanEvidence(result.neighborhood.isolatedHotspot)}</dd>
                  </div>
                  <div>
                    <dt>Median eligible-neighbor return</dt>
                    <dd>{formatAnalysisPercentage(result.neighborhood.medianEligibleNeighborGrossTotalReturn)}</dd>
                  </div>
                  <div>
                    <dt>Center-minus-median gap</dt>
                    <dd>
                      {formatPercentagePoints(result.neighborhood.centerMinusMedianNeighborReturnPercentagePoints)}
                    </dd>
                  </div>
                </dl>
              </section>
            )}
          </div>
        </details>
      )}
    </div>
  );
}

function renderPanelState(error, isLoading, result) {
  if (error) {
    return (
      <div className="historical-analysis-state historical-analysis-error" role="alert">
        <strong>Parameter analysis request failed</strong>
        <span>{error}</span>
      </div>
    );
  }

  if (isLoading) {
    return (
      <div className="historical-analysis-state historical-analysis-loading" role="status" aria-live="polite">
        <span className="loading-indicator" aria-hidden="true" />
        <span>Analysing historical parameter robustness...</span>
      </div>
    );
  }

  if (result?.available === false) {
    return (
      <div className="historical-analysis-unavailable">
        <div className="analysis-unavailable">
          <strong>Historical parameter evidence is unavailable</strong>
          <span>{result.unavailableReason || "—"}</span>
        </div>
        <p className="historical-analysis-disclaimer">{EVIDENCE_DISCLAIMER}</p>
      </div>
    );
  }

  if (result?.available === true) {
    return <AvailableAnalysis result={result} />;
  }

  return (
    <div className="historical-analysis-state historical-analysis-initial">
      Run the advanced analysis to examine whether historically strong moving-average settings remain consistent across
      time periods and nearby parameter values.
    </div>
  );
}

export default function HistoricalParameterAnalysisPanel({ result, error, isLoading, panelRef }) {
  return (
    <section
      ref={panelRef}
      className="panel historical-parameter-analysis-panel"
      aria-busy={isLoading}
      aria-labelledby="historical-parameter-analysis-title"
    >
      <header className="analysis-panel-heading">
        <h2 id="historical-parameter-analysis-title">Advanced Parameter Analysis</h2>
        <p>Historical consistency across time periods and nearby moving-average combinations.</p>
      </header>
      {renderPanelState(error, isLoading, result)}
    </section>
  );
}
