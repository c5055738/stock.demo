import { formatFixed } from "../utils/formatters.js";

function getReturnPresentation(returnPercentage) {
  if (typeof returnPercentage !== "number" || !Number.isFinite(returnPercentage)) {
    return { className: "trade-return-neutral", displayValue: "-" };
  }

  if (returnPercentage > 0) {
    return { className: "trade-return-positive", displayValue: `${formatFixed(returnPercentage)}%` };
  }

  if (returnPercentage < 0) {
    return { className: "trade-return-negative", displayValue: `${formatFixed(returnPercentage)}%` };
  }

  return { className: "trade-return-neutral", displayValue: `${formatFixed(returnPercentage)}%` };
}

export default function TradeTable({ trades }) {
  const completedTrades = Array.isArray(trades) ? trades : [];
  const tradeCount = completedTrades.length;

  return (
    <section className="panel trade-details-panel" aria-labelledby="trade-details-title">
      <header className="trade-details-header">
        <h2 id="trade-details-title">Trade Details</h2>
        <p className="trade-details-summary">
          {tradeCount} completed {tradeCount === 1 ? "trade" : "trades"}
        </p>
      </header>

      {tradeCount === 0 ? (
        <div className="trade-table-empty" role="status">
          <strong>No completed trades</strong>
          <p>No completed buy-sell trades were generated for the selected stock, date range, and moving-average parameters.</p>
          <span>Try a longer date range or different moving-average periods to generate more complete signal cycles.</span>
        </div>
      ) : (
        <div className="table-wrap trade-table-wrap">
          <table className="trade-details-table" aria-label="Completed trade details">
            <thead>
              <tr>
                <th scope="col">Buy Date</th>
                <th scope="col">Sell Date</th>
                <th scope="col">Buy Price</th>
                <th scope="col">Sell Price</th>
                <th scope="col">Holding Days</th>
                <th scope="col">Return %</th>
              </tr>
            </thead>
            <tbody>
              {completedTrades.map((trade, index) => {
                const returnPresentation = getReturnPresentation(trade.returnPercentage);

                return (
                  <tr key={`${trade.buyDate}-${trade.sellDate}-${index}`}>
                    <td className="trade-date-cell">{trade.buyDate}</td>
                    <td className="trade-date-cell">{trade.sellDate}</td>
                    <td className="trade-price-cell">{formatFixed(trade.buyPrice)}</td>
                    <td className="trade-price-cell">{formatFixed(trade.sellPrice)}</td>
                    <td className="trade-holding-cell">{trade.holdingDays}</td>
                    <td className={`trade-return-cell ${returnPresentation.className}`}>
                      {returnPresentation.displayValue}
                    </td>
                  </tr>
                );
              })}
            </tbody>
          </table>
        </div>
      )}
    </section>
  );
}
