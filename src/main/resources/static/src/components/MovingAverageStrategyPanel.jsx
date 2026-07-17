export default function MovingAverageStrategyPanel() {
  return (
    <section className="panel ma-panel">
      <div className="ma-copy">
        <span className="strategy-icon">⌁</span>
        <div>
          <h2>Moving Average Crossover Strategy</h2>
          <p>
            This strategy generates buy signals when the short-term moving average crosses above the long-term moving
            average, and sell signals when it crosses below.
          </p>
          <div className="ma-tip">Short-term MA reacts faster; long-term MA is smoother.</div>
        </div>
      </div>
      <div className="ma-illustration" aria-label="Moving average crossover illustration">
        <div className="ma-chart-toolbar">
          <span><i className="legend-price"></i>Price</span>
          <span><i className="legend-short"></i>Short-term MA</span>
          <span><i className="legend-long"></i>Long-term MA</span>
        </div>
        <svg viewBox="0 0 720 300" role="img">
          <defs>
            <linearGradient id="maGlow" x1="0" x2="0" y1="0" y2="1">
              <stop offset="0%" stopColor="#20e38a" stopOpacity="0.22" />
              <stop offset="100%" stopColor="#20e38a" stopOpacity="0" />
            </linearGradient>
          </defs>
          <path className="ma-grid" d="M36 48H684M36 102H684M36 156H684M36 210H684M36 264H684" />
          <path className="ma-grid faint" d="M96 34V272M198 34V272M300 34V272M402 34V272M504 34V272M606 34V272" />
          <path className="price-fill" d="M42 212L82 198L122 221L162 188L202 182L242 154L282 168L322 118L362 86L402 96L442 76L482 126L522 116L562 152L602 142L642 176L682 158V270H42Z" />
          <path className="price-line" d="M42 212L82 198L122 221L162 188L202 182L242 154L282 168L322 118L362 86L402 96L442 76L482 126L522 116L562 152L602 142L642 176L682 158" />
          <path className="short-line" d="M42 218C104 212 128 204 170 188C214 171 238 152 284 145C326 139 346 101 386 92C430 82 454 100 486 116C526 136 554 136 594 146C634 156 654 164 682 160" />
          <path className="long-line" d="M42 226C118 220 164 205 222 184C282 162 326 142 378 126C426 112 468 112 514 124C574 138 626 154 682 170" />
          <g className="buy-marker">
            <circle cx="250" cy="158" r="11" />
            <path d="M250 142V174M238 154L250 142L262 154" />
            <text x="264" y="150">Buy signal</text>
          </g>
          <g className="sell-marker">
            <circle cx="548" cy="138" r="11" />
            <path d="M548 122V154M536 142L548 154L560 142" />
            <text x="562" y="134">Sell signal</text>
          </g>
        </svg>
      </div>
    </section>
  );
}
