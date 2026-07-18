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

const MIN_VISIBLE_LOGICAL_SLOTS = 12;
const VIEWPORT_EDGE_PADDING_PIXELS = 36;

function setCandlestickViewport(chart, pointCount, containerWidth) {
  if (!chart || pointCount <= 0) {
    return;
  }

  const safeContainerWidth = Math.max(1, containerWidth);
  const edgePadding = Math.max(1, (pointCount * VIEWPORT_EDGE_PADDING_PIXELS) / safeContainerWidth);
  const minimumSlotPadding = Math.max(0, (MIN_VISIBLE_LOGICAL_SLOTS - pointCount) / 2);
  const logicalPadding = Math.max(edgePadding, minimumSlotPadding);

  chart.timeScale().setVisibleLogicalRange({
    from: -logicalPadding,
    to: pointCount - 1 + logicalPadding,
  });
}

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
  const hasMarketData = prices.length > 0;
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
    if (!chartContainerRef.current || chartError || !hasMarketData) {
      return undefined;
    }

    const chart = createChart(chartContainerRef.current, {
      autoSize: true,
      height: 320,
      layout: {
        background: { type: ColorType.Solid, color: "#07131c" },
        textColor: "#cbd5e1",
        fontFamily: "Inter, ui-sans-serif, system-ui, sans-serif",
        attributionLogo: false,
      },
      localization: { locale: "en-US", dateFormat: "MMM dd, yyyy" },
      grid: {
        vertLines: { color: "rgba(71, 91, 119, 0.25)", style: 1 },
        horzLines: { color: "rgba(71, 91, 119, 0.32)" },
      },
      crosshair: {
        mode: CrosshairMode.Normal,
        vertLine: { color: "#94a3b8", labelBackgroundColor: "#374151", style: 2 },
        horzLine: { color: "#94a3b8", labelBackgroundColor: "#374151", style: 2 },
      },
      rightPriceScale: { borderVisible: false, entireTextOnly: true, minimumWidth: 72 },
      timeScale: {
        borderVisible: false,
        timeVisible: false,
        secondsVisible: false,
        rightOffset: 8,
        minimumHeight: 34,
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
      const tooltipWidth = 220;
      const tooltipHeight = 164;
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
  }, [chartError, hasMarketData]);

  useEffect(() => {
    if (!chartRef.current || !candleSeriesRef.current || !volumeSeriesRef.current) {
      return;
    }

    candleSeriesRef.current.setData(createCandlestickData(visiblePrices));
    volumeSeriesRef.current.setData(createVolumeData(visiblePrices));
    setCandlestickViewport(
      chartRef.current,
      visiblePrices.length,
      chartContainerRef.current?.clientWidth ?? 0,
    );
    setHoveredPrice(null);
    setChartTooltip(null);
  }, [visiblePrices]);

  return (
    <section className="panel candlestick-panel" aria-labelledby="candlestick-chart-title">
      <div className="candlestick-header">
        <div>
          <h2 id="candlestick-chart-title">{stockLabel}</h2>
          <div className="quote-line">
            <span>Latest close</span>
            <strong className="quote-price">{formatFixed(latestPrice?.close)}</strong>
          </div>
        </div>
        <div className="range-tabs" aria-label="Chart range">
          {CHART_RANGES.map((range) => (
            <button
              className={selectedRange === range.value ? "active" : ""}
              aria-label={`Show ${range.label} price history`}
              aria-pressed={selectedRange === range.value}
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
        <div className="candlestick-state error" role="alert">{chartError}</div>
      ) : !hasMarketData ? (
        <div className="candlestick-state" role="status">
          <strong>No market data available</strong>
          <span>No candlestick price history was returned for this stock.</span>
        </div>
      ) : (
        <div className="candlestick-shell">
          <div
            aria-label={`${stockLabel} candlestick price chart with volume, zoom, pan, and crosshair details`}
            className="candlestick-chart"
            ref={chartContainerRef}
            role="img"
          />
          {chartTooltip && <CandlestickTooltip tooltip={chartTooltip} />}
        </div>
      )}
    </section>
  );
}
