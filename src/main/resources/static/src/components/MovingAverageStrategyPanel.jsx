import { useEffect, useRef } from "react";
import Chart from "chart.js/auto";

const EMPTY_SERIES = Object.freeze([]);
const MIN_VISIBLE_MARKET_DAYS = 20;

function applyChartViewport(chart, marketDates, viewportRef, start, visiblePointCount) {
  const totalPointCount = marketDates.length;
  const boundedVisiblePointCount = Math.min(totalPointCount, Math.max(1, visiblePointCount));
  const boundedStart = Math.min(Math.max(0, start), totalPointCount - boundedVisiblePointCount);
  const end = boundedStart + boundedVisiblePointCount - 1;
  const isFullRange = boundedStart === 0 && end === totalPointCount - 1;

  viewportRef.current = { start: boundedStart, end };
  chart.options.scales.x.min = isFullRange ? undefined : marketDates[boundedStart];
  chart.options.scales.x.max = isFullRange ? undefined : marketDates[end];
  chart.update("none");

  return !isFullRange;
}

function zoomChartViewport(chart, marketDates, viewportRef, zoomIn, anchorRatio = 0.5) {
  if (!chart || marketDates.length === 0) {
    return false;
  }

  const totalPointCount = marketDates.length;
  const minimumVisiblePointCount = Math.min(MIN_VISIBLE_MARKET_DAYS, totalPointCount);
  const { start, end } = viewportRef.current;
  const currentVisiblePointCount = end - start + 1;
  let nextVisiblePointCount = zoomIn
    ? Math.max(minimumVisiblePointCount, Math.floor(currentVisiblePointCount * 0.82))
    : Math.min(totalPointCount, Math.ceil(currentVisiblePointCount * 1.22));

  if (zoomIn && nextVisiblePointCount === currentVisiblePointCount && currentVisiblePointCount > minimumVisiblePointCount) {
    nextVisiblePointCount = currentVisiblePointCount - 1;
  }

  if (nextVisiblePointCount === currentVisiblePointCount) {
    return false;
  }

  const boundedAnchorRatio = Math.min(1, Math.max(0, anchorRatio));
  const anchorIndex = start + boundedAnchorRatio * (currentVisiblePointCount - 1);
  const nextStart = Math.round(anchorIndex - boundedAnchorRatio * (nextVisiblePointCount - 1));
  applyChartViewport(chart, marketDates, viewportRef, nextStart, nextVisiblePointCount);
  return true;
}

function resetChartViewport(chart, marketDates, viewportRef) {
  if (!chart || marketDates.length === 0) {
    return;
  }

  applyChartViewport(chart, marketDates, viewportRef, 0, marketDates.length);
}

function MovingAverageChart({ longMovingAverageSeries, marketPriceSeries, shortMovingAverageSeries, tradeSignals }) {
  const canvasRef = useRef(null);
  const chartRef = useRef(null);
  const marketDatesRef = useRef([]);
  const viewportRef = useRef({ start: 0, end: 0 });

  function handleZoomIn() {
    zoomChartViewport(chartRef.current, marketDatesRef.current, viewportRef, true);
  }

  function handleZoomOut() {
    zoomChartViewport(chartRef.current, marketDatesRef.current, viewportRef, false);
  }

  function handleResetZoom() {
    resetChartViewport(chartRef.current, marketDatesRef.current, viewportRef);
  }

  useEffect(() => {
    if (!canvasRef.current || marketPriceSeries.length === 0) {
      return undefined;
    }

    chartRef.current?.destroy();
    chartRef.current = null;

    const marketDates = marketPriceSeries.map((point) => point.date);
    marketDatesRef.current = marketDates;
    viewportRef.current = { start: 0, end: marketDates.length - 1 };
    const shortValuesByDate = new Map(shortMovingAverageSeries.map((point) => [point.date, point.value]));
    const longValuesByDate = new Map(longMovingAverageSeries.map((point) => [point.date, point.value]));
    const buySignals = tradeSignals
      .filter((signal) => signal.type === "BUY")
      .map((signal) => ({ x: signal.date, y: signal.price }));
    const sellSignals = tradeSignals
      .filter((signal) => signal.type === "SELL")
      .map((signal) => ({ x: signal.date, y: signal.price }));

    chartRef.current = new Chart(canvasRef.current.getContext("2d"), {
      type: "line",
      data: {
        labels: marketDates,
        datasets: [
          {
            label: "Price",
            data: marketPriceSeries.map((point) => point.close),
            borderColor: "#e5e7eb",
            backgroundColor: "transparent",
            borderWidth: 1.5,
            pointRadius: 0,
            pointHoverRadius: 3,
            tension: 0,
          },
          {
            label: "Short-term MA",
            data: marketDates.map((date) => shortValuesByDate.get(date) ?? null),
            borderColor: "#0d8bff",
            backgroundColor: "transparent",
            borderWidth: 2,
            pointRadius: 0,
            pointHoverRadius: 3,
            spanGaps: false,
            tension: 0,
          },
          {
            label: "Long-term MA",
            data: marketDates.map((date) => longValuesByDate.get(date) ?? null),
            borderColor: "#ff9f0a",
            backgroundColor: "transparent",
            borderWidth: 2,
            pointRadius: 0,
            pointHoverRadius: 3,
            spanGaps: false,
            tension: 0,
          },
          {
            label: "Buy Signal",
            data: buySignals,
            showLine: false,
            borderColor: "#20e38a",
            backgroundColor: "#07131c",
            borderWidth: 2,
            pointBorderColor: "#20e38a",
            pointBackgroundColor: "#07131c",
            pointRadius: 5,
            pointHoverRadius: 7,
            pointStyle: "circle",
          },
          {
            label: "Sell Signal",
            data: sellSignals,
            showLine: false,
            borderColor: "#ff3b3b",
            backgroundColor: "#07131c",
            borderWidth: 2,
            pointBorderColor: "#ff3b3b",
            pointBackgroundColor: "#07131c",
            pointRadius: 5,
            pointHoverRadius: 7,
            pointStyle: "circle",
          },
        ],
      },
      options: {
        responsive: true,
        maintainAspectRatio: false,
        animation: { duration: 450, easing: "easeOutQuart" },
        interaction: { mode: "nearest", intersect: false },
        layout: { padding: { top: 3, right: 5, bottom: 0, left: 0 } },
        plugins: {
          legend: { display: false },
          tooltip: { enabled: true },
        },
        scales: {
          x: {
            grid: { color: "rgba(148, 163, 184, 0.07)", drawBorder: false },
            ticks: {
              autoSkip: true,
              color: "#aebbcf",
              font: { size: 10 },
              maxRotation: 0,
              maxTicksLimit: 7,
            },
          },
          y: {
            grid: { color: "rgba(148, 163, 184, 0.1)", drawBorder: false },
            ticks: {
              color: "#aebbcf",
              font: { size: 10 },
              maxTicksLimit: 6,
            },
          },
        },
      },
    });

    const canvas = canvasRef.current;
    let activePan = null;

    const handleWheel = (event) => {
      if (!chartRef.current || event.deltaY === 0) {
        return;
      }

      event.preventDefault();

      const { chartArea } = chartRef.current;
      const canvasBounds = canvas.getBoundingClientRect();
      const chartWidth = Math.max(1, chartArea.right - chartArea.left);
      const pointerX = event.clientX - canvasBounds.left;
      const anchorRatio = Math.min(1, Math.max(0, (pointerX - chartArea.left) / chartWidth));
      zoomChartViewport(
        chartRef.current,
        marketDates,
        viewportRef,
        event.deltaY < 0,
        anchorRatio,
      );
    };

    const handlePointerDown = (event) => {
      const { start, end } = viewportRef.current;
      if (event.button !== 0 || end - start + 1 >= marketDates.length) {
        return;
      }

      activePan = {
        pointerId: event.pointerId,
        start,
        startX: event.clientX,
        visiblePointCount: end - start + 1,
      };
      canvas.setPointerCapture?.(event.pointerId);
      canvas.classList.add("is-panning");
    };

    const handlePointerMove = (event) => {
      if (!activePan || event.pointerId !== activePan.pointerId || !chartRef.current) {
        return;
      }

      const chartWidth = Math.max(1, chartRef.current.chartArea.right - chartRef.current.chartArea.left);
      const pointShift = Math.round(
        ((activePan.startX - event.clientX) / chartWidth) * activePan.visiblePointCount,
      );
      applyChartViewport(
        chartRef.current,
        marketDates,
        viewportRef,
        activePan.start + pointShift,
        activePan.visiblePointCount,
      );
      event.preventDefault();
    };

    const stopPan = (event) => {
      if (!activePan || event.pointerId !== activePan.pointerId) {
        return;
      }

      if (canvas.hasPointerCapture?.(event.pointerId)) {
        canvas.releasePointerCapture(event.pointerId);
      }
      activePan = null;
      canvas.classList.remove("is-panning");
    };

    canvas.addEventListener("wheel", handleWheel, { passive: false });
    canvas.addEventListener("pointerdown", handlePointerDown);
    canvas.addEventListener("pointermove", handlePointerMove);
    canvas.addEventListener("pointerup", stopPan);
    canvas.addEventListener("pointercancel", stopPan);

    return () => {
      canvas.removeEventListener("wheel", handleWheel);
      canvas.removeEventListener("pointerdown", handlePointerDown);
      canvas.removeEventListener("pointermove", handlePointerMove);
      canvas.removeEventListener("pointerup", stopPan);
      canvas.removeEventListener("pointercancel", stopPan);
      canvas.classList.remove("is-panning");
      chartRef.current?.destroy();
      chartRef.current = null;
      marketDatesRef.current = [];
      viewportRef.current = { start: 0, end: 0 };
    };
  }, [longMovingAverageSeries, marketPriceSeries, shortMovingAverageSeries, tradeSignals]);

  return (
    <>
      <div className="moving-average-header-row">
        <div className="moving-average-legend" aria-label="Chart legend" role="list">
          <span role="listitem"><i className="moving-average-legend-line legend-price" aria-hidden="true" />Price</span>
          <span role="listitem"><i className="moving-average-legend-line legend-short" aria-hidden="true" />Short-term MA</span>
          <span role="listitem"><i className="moving-average-legend-line legend-long" aria-hidden="true" />Long-term MA</span>
          <span role="listitem"><i className="moving-average-legend-signal legend-buy" aria-hidden="true" />Buy Signal</span>
          <span role="listitem"><i className="moving-average-legend-signal legend-sell" aria-hidden="true" />Sell Signal</span>
        </div>
        <div className="moving-average-toolbar">
          <span className="moving-average-zoom-hint" id="moving-average-zoom-hint">
            Scroll to zoom · Drag to pan
          </span>
          <div className="moving-average-zoom-controls" aria-label="Moving average chart zoom controls">
            <button aria-label="Zoom in" onClick={handleZoomIn} title="Zoom in" type="button">+</button>
            <button aria-label="Zoom out" onClick={handleZoomOut} title="Zoom out" type="button">−</button>
            <button aria-label="Reset moving average chart zoom" onClick={handleResetZoom} type="button">Reset zoom</button>
          </div>
        </div>
      </div>
      <div className="moving-average-chart-frame">
        <canvas
          aria-describedby="moving-average-zoom-hint"
          aria-label="Historical market price with short-term and long-term moving averages and completed-trade buy and sell signals"
          ref={canvasRef}
          role="img"
        >
          Historical market price, moving averages, and completed-trade signals.
        </canvas>
      </div>
    </>
  );
}

export default function MovingAverageStrategyPanel({ result }) {
  const marketPriceSeries = result?.marketPriceSeries ?? EMPTY_SERIES;
  const shortMovingAverageSeries = result?.shortMovingAverageSeries ?? EMPTY_SERIES;
  const longMovingAverageSeries = result?.longMovingAverageSeries ?? EMPTY_SERIES;
  const tradeSignals = result?.tradeSignals ?? EMPTY_SERIES;

  return (
    <section className="strategy-analysis-row" aria-label="Moving average strategy analysis">
      <article className="panel strategy-performance-panel">
        <header className="strategy-performance-heading">
          <span className="strategy-performance-icon" aria-hidden="true">↗</span>
          <h2>Strategy Performance</h2>
        </header>
        <p className="strategy-performance-description">
          This strategy generates buy signals when the short-term moving average crosses above the long-term moving
          average, and sell signals when it crosses below.
        </p>
        <div className="strategy-performance-tip">
          <strong>Short-term MA reacts faster;</strong>
          <span>long-term MA is smoother.</span>
        </div>
      </article>

      <article className="panel moving-average-panel" aria-label="Moving Average Strategy Chart">
        <MovingAverageChart
          longMovingAverageSeries={longMovingAverageSeries}
          marketPriceSeries={marketPriceSeries}
          shortMovingAverageSeries={shortMovingAverageSeries}
          tradeSignals={tradeSignals}
        />
      </article>
    </section>
  );
}
