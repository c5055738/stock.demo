import DashboardHeader from "./DashboardHeader.jsx";

export default function DashboardShell({ children, controls }) {
  return (
    <div className="dashboard-shell">
      <a className="skip-link" href="#main-results">Skip to backtest results</a>
      <div className="dashboard-top-area">
        <DashboardHeader />
        <div className="top-controls-region">
          {controls}
        </div>
      </div>
      <div className="dashboard-body">
        {children}
      </div>
    </div>
  );
}
