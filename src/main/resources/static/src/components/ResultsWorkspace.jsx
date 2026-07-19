import SectionPanel from "./SectionPanel.jsx";

export default function ResultsWorkspace({ children, endDate, error, isLoading, result, startDate, symbol }) {
  const hasResult = Boolean(result);
  const displayedSymbol = result?.symbol ?? symbol;
  const displayedStartDate = result?.startDate ?? startDate;
  const displayedEndDate = result?.endDate ?? endDate;
  const dateDescription =
    displayedStartDate && displayedEndDate
      ? `${displayedStartDate} to ${displayedEndDate}`
      : "Select a valid market date range to begin.";

  let statusContent = null;
  let resultContent = null;

  if (error) {
    statusContent = (
      <div className="state-message error-state" role="alert">
        <strong>Backtest could not be completed</strong>
        <span>{error}</span>
      </div>
    );
  } else if (isLoading) {
    statusContent = (
      <div className="state-message loading-state" role="status">
        <span className="loading-indicator" aria-hidden="true" />
        <div>
          <strong>Running historical backtest</strong>
          <span>Updating results for the selected stock, dates, and moving averages.</span>
        </div>
      </div>
    );
  } else if (hasResult) {
    resultContent = <div className="results-content">{children}</div>;
  } else {
    statusContent = (
      <div className="state-message empty-state">
        <strong>Configure a historical backtest</strong>
        <span>Choose a stock, moving-average strategy, and date range, then run the backtest.</span>
      </div>
    );
  }

  return (
    <main id="main-results" className="results-workspace" aria-busy={!error && isLoading} tabIndex="-1">
      <SectionPanel
        className="workspace-intro"
        description={`${displayedSymbol} · ${dateDescription}`}
        title="Backtest Results"
      >
        {statusContent && <div className="workspace-status" aria-live="polite">{statusContent}</div>}
      </SectionPanel>

      {resultContent}
    </main>
  );
}
