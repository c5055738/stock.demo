import { useEffect, useMemo, useRef, useState } from "react";
import {
  CandlestickSeries,
  ColorType,
  CrosshairMode,
  HistogramSeries,
  createChart,
} from "lightweight-charts";
import { CHART_RANGES, DEFAULT_DASHBOARD_STATE, STOCKS } from "../constants/dashboardConfig.js";
import { createCandlestickData, createVolumeData, filterPricesByRange } from "../utils/chartUtils.js";
import { formatChartDate, formatCompactNumber, formatFixed } from "../utils/formatters.js";

function CandlestickTooltip({ tooltip }) {
  const { price } = tooltip;

  return (
    <div className="candlestick-tooltip" style={{ left: `${tooltip.x}px`, top: `${tooltip.y}px` }}>
      <div><span>Date:</span><strong>{formatChartDate(price.date)}</strong></div>
      <div><span>Close:</span><strong>{formatFixed(price.close)}</strong></div>
      <div><span>Open:</span><strong>{formatFixed(price.open)}</strong></div>
      <div><span>High:</span><strong>{formatFixed(price.high)}</strong></div>
      <div><span>Low:</span><strong>{formatFixed(price.low)}</strong></div>
      <div><span>Volume:</span><strong>{formatCompactNumber(price.volume)}</strong></div>
    </div>
  );
}

export default function CandlestickChart({ prices, priceError, symbol }) {
  const chartContainerRef = useRef(null);
  const chartRef = useRef(null);
  const candleSeriesRef = useRef(null);
  const volumeSeriesRef = useRef(null);
  const visiblePricesRef = useRef([]);
  const [selectedRange, setSelectedRange] = useState(DEFAULT_DASHBOARD_STATE.chartRange);
  const [hoveredPrice, setHoveredPrice] = useState(null);
  const [chartTooltip, setChartTooltip] = useState(null);

  const visiblePrices = useMemo(() => filterPricesByRange(prices, selectedRange), [prices, selectedRange]);
  visiblePricesRef.current = visiblePrices;
  const latestPrice = visiblePrices[visiblePrices.length - 1] ?? prices[prices.length - 1] ?? null;
  const displayedPrice = hoveredPrice ?? latestPrice;
  const stockLabel = STOCKS.find((stock) => stock.value === symbol)?.label ?? `${symbol}, Inc. (${symbol})`;
  const chartError = priceError ? "Could not load price history for this stock." : "";

  useEffect(() => {
    setHoveredPrice(null);
    setChartTooltip(null);
  }, [symbol]);

  useEffect(() => {
    if (!chartContainerRef.current || chartError) {
      return undefined;
    }

    const chart = createChart(chartContainerRef.current, {
      autoSize: true,
      height: 560,
      layout: {
        background: { type: ColorType.Solid, color: "#151a24" },
        textColor: "#cbd5e1",
        fontFamily: "Arial, sans-serif",
        attributionLogo: false,
      },
      localization: { locale: "en-US", dateFormat: "MMM dd, yyyy" },
      grid: { vertLines: { color: "#2a3342", style: 1 }, horzLines: { color: "#2f3948" } },
      crosshair: {
        mode: CrosshairMode.Normal,
        vertLine: { color: "#94a3b8", labelBackgroundColor: "#374151", style: 2 },
        horzLine: { color: "#94a3b8", labelBackgroundColor: "#374151", style: 2 },
      },
      rightPriceScale: { borderVisible: false, entireTextOnly: true, minimumWidth: 92 },
      timeScale: {
        borderVisible: false,
        timeVisible: true,
        secondsVisible: false,
        rightOffset: 8,
        minimumHeight: 56,
      },
    });

    const candleSeries = chart.addSeries(CandlestickSeries, {
      upColor: "#00897b",
      downColor: "#d32f2f",
      borderUpColor: "#00897b",
      borderDownColor: "#d32f2f",
      wickUpColor: "#00897b",
      wickDownColor: "#d32f2f",
    });
    const volumeSeries = chart.addSeries(HistogramSeries, {
      color: "#d1d5db",
      lastValueVisible: false,
      priceLineVisible: false,
      priceFormat: { type: "volume" },
      priceScaleId: "",
    });

    chart.priceScale("").applyOptions({ scaleMargins: { top: 0.86, bottom: 0.08 } });
    chartRef.current = chart;
    candleSeriesRef.current = candleSeries;
    volumeSeriesRef.current = volumeSeries;

    const handleCrosshairMove = (param) => {
      if (!param.time) {
        setHoveredPrice(null);
        setChartTooltip(null);
        return;
      }

      const candle = param.seriesData.get(candleSeries);
      if (!candle) {
        setHoveredPrice(null);
        setChartTooltip(null);
        return;
      }

      const volume = visiblePricesRef.current.find((price) => price.date === param.time)?.volume ?? 0;
      const point = param.point ?? { x: 0, y: 0 };
      const chartWidth = chartContainerRef.current?.clientWidth ?? 0;
      const chartHeight = chartContainerRef.current?.clientHeight ?? 0;
      const tooltipWidth = 260;
      const tooltipHeight = 190;
      const x = point.x + tooltipWidth + 28 > chartWidth ? point.x - tooltipWidth - 18 : point.x + 18;
      const y = Math.max(14, Math.min(point.y - 82, chartHeight - tooltipHeight - 16));
      const price = {
        date: param.time,
        open: candle.open,
        high: candle.high,
        low: candle.low,
        close: candle.close,
        volume,
      };

      setHoveredPrice(price);
      setChartTooltip({ x: Math.max(14, x), y, price });
    };

    chart.subscribeCrosshairMove(handleCrosshairMove);

    return () => {
      chart.unsubscribeCrosshairMove(handleCrosshairMove);
      chart.remove();
      chartRef.current = null;
      candleSeriesRef.current = null;
      volumeSeriesRef.current = null;
    };
  }, [chartError]);

  useEffect(() => {
    if (!chartRef.current || !candleSeriesRef.current || !volumeSeriesRef.current) {
      return;
    }

    candleSeriesRef.current.setData(createCandlestickData(visiblePrices));
    volumeSeriesRef.current.setData(createVolumeData(visiblePrices));
    chartRef.current.timeScale().fitContent();
    setHoveredPrice(null);
    setChartTooltip(null);
  }, [visiblePrices]);

  return (
    <section className="panel candlestick-panel">
      <div className="candlestick-header">
        <div>
          <h2>{stockLabel}</h2>
          <div className="quote-line"><span className="quote-price">{formatFixed(latestPrice?.close)}</span></div>
        </div>
        <div className="range-tabs" aria-label="Chart range">
          {CHART_RANGES.map((range) => (
            <button
              className={selectedRange === range.value ? "active" : ""}
              key={range.value}
              type="button"
              onClick={() => setSelectedRange(range.value)}
            >
              {range.label}
            </button>
          ))}
        </div>
      </div>

      {displayedPrice && (
        <div className="ohlc-strip">
          <span>Date: {displayedPrice.date}</span>
          <span>Open: {formatFixed(displayedPrice.open)}</span>
          <span>High: {formatFixed(displayedPrice.high)}</span>
          <span>Low: {formatFixed(displayedPrice.low)}</span>
          <span>Close: {formatFixed(displayedPrice.close)}</span>
          <span>Volume: {formatCompactNumber(displayedPrice.volume)}</span>
        </div>
      )}

      {chartError ? (
        <div className="error">{chartError}</div>
      ) : (
        <div className="candlestick-shell">
          <div className="candlestick-chart" ref={chartContainerRef} />
          {chartTooltip && <CandlestickTooltip tooltip={chartTooltip} />}
        </div>
      )}
    </section>
  );
}
