export default function DashboardHeader() {
  return (
    <header className="dashboard-header">
      <div className="dashboard-header-inner">
        <div className="product-mark" aria-hidden="true">S</div>
        <div>
          <h1>Stock Strategy Backtest</h1>
          <p className="product-subtitle">Explainable historical strategy research</p>
        </div>
      </div>
    </header>
  );
}
