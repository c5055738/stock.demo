import { formatFixed } from "../utils/formatters.js";

export default function TradeTable({ trades }) {
  return (
    <section className="panel">
      <h2>Trade Details</h2>
      <div className="table-wrap">
        <table>
          <thead>
            <tr>
              <th>Buy Date</th><th>Sell Date</th><th>Buy Price</th><th>Sell Price</th><th>Holding Days</th><th>Return %</th>
            </tr>
          </thead>
          <tbody>
            {trades.map((trade, index) => (
              <tr key={`${trade.buyDate}-${trade.sellDate}-${index}`}>
                <td>{trade.buyDate}</td>
                <td>{trade.sellDate}</td>
                <td>{formatFixed(trade.buyPrice)}</td>
                <td>{formatFixed(trade.sellPrice)}</td>
                <td>{trade.holdingDays}</td>
                <td className={trade.returnPercentage >= 0 ? "trade-return-positive" : "trade-return-negative"}>
                  {formatFixed(trade.returnPercentage)}%
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </section>
  );
}
