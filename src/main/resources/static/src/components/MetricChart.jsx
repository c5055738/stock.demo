import { useEffect, useRef } from "react";
import Chart from "chart.js/auto";

export default function MetricChart({ chartSpec }) {
  const canvasRef = useRef(null);
  const chartRef = useRef(null);

  useEffect(() => {
    if (!canvasRef.current || !chartSpec) {
      return undefined;
    }

    chartRef.current?.destroy();
    chartRef.current = null;

    const context = canvasRef.current.getContext("2d");
    const centerTextPlugin = {
      id: "centerText",
      afterDraw(chart) {
        if (chartSpec.type !== "doughnut" || !chartSpec.centerText) {
          return;
        }

        const { ctx, chartArea } = chart;
        ctx.save();
        ctx.fillStyle = "#ffffff";
        ctx.font = "900 22px Arial";
        ctx.textAlign = "center";
        ctx.textBaseline = "middle";
        ctx.fillText(chartSpec.centerText, (chartArea.left + chartArea.right) / 2, (chartArea.top + chartArea.bottom) / 2 - 8);
        ctx.fillStyle = "#cbd5e1";
        ctx.font = "800 13px Arial";
        ctx.fillText("Win Rate", (chartArea.left + chartArea.right) / 2, (chartArea.top + chartArea.bottom) / 2 + 18);
        ctx.restore();
      },
    };

    const glowPlugin = {
      id: "metricGlow",
      beforeDatasetDraw(chart) {
        chart.ctx.save();
        chart.ctx.shadowColor = chartSpec.color;
        chart.ctx.shadowBlur = chartSpec.type === "bar" ? 8 : 12;
      },
      afterDatasetDraw(chart) {
        chart.ctx.restore();
      },
    };

    chartRef.current = new Chart(context, {
      type: chartSpec.type,
      data: {
        labels: chartSpec.labels,
        datasets: [
          {
            data: chartSpec.data,
            borderColor: chartSpec.type === "doughnut" ? [chartSpec.color, chartSpec.mutedColor] : chartSpec.color,
            backgroundColor(chartContext) {
              const { chart } = chartContext;
              const { chartArea } = chart;

              if (chartSpec.type === "doughnut") return [chartSpec.color, chartSpec.mutedColor];
              if (chartSpec.type === "bar") return chartSpec.color;
              if (!chartArea) return chartSpec.color;

              const gradient = chart.ctx.createLinearGradient(0, chartArea.top, 0, chartArea.bottom);
              gradient.addColorStop(0, `${chartSpec.color}88`);
              gradient.addColorStop(0.6, `${chartSpec.color}28`);
              gradient.addColorStop(1, `${chartSpec.color}00`);
              return gradient;
            },
            borderWidth: chartSpec.type === "bar" ? 0 : 2,
            borderRadius: chartSpec.type === "bar" ? 4 : 0,
            barPercentage: chartSpec.indexAxis === "y" ? 0.7 : 0.55,
            categoryPercentage: chartSpec.indexAxis === "y" ? 0.76 : 0.82,
            cutout: chartSpec.type === "doughnut" ? "64%" : undefined,
            fill: chartSpec.fill,
            pointRadius: 0,
            pointHoverRadius: 0,
            tension: chartSpec.type === "line" ? 0.35 : 0,
          },
        ],
      },
      options: {
        indexAxis: chartSpec.indexAxis,
        responsive: true,
        maintainAspectRatio: chartSpec.type === "doughnut",
        animation: { duration: 800, easing: "easeOutQuart" },
        plugins: { legend: { display: false }, tooltip: { enabled: false } },
        scales:
          chartSpec.type === "doughnut"
            ? {}
            : {
                x: {
                  display: true,
                  grid: {
                    color: "rgba(148, 163, 184, 0.12)",
                    display: chartSpec.indexAxis === "y" || chartSpec.type === "line",
                  },
                  ticks: {
                    color: "#cbd5e1",
                    callback(value) {
                      return chartSpec.indexAxis === "y"
                        ? `${value}${chartSpec.axisSuffix ?? ""}`
                        : this.getLabelForValue(value);
                    },
                    maxRotation: 0,
                    autoSkip: true,
                    maxTicksLimit: chartSpec.indexAxis === "y" ? 6 : 5,
                    font: { size: 11 },
                  },
                },
                y: {
                  beginAtZero: chartSpec.type === "bar" && chartSpec.indexAxis !== "y",
                  display: true,
                  grid: { color: "rgba(148, 163, 184, 0.14)", drawBorder: false },
                  max: chartSpec.suggestedMax,
                  ticks: {
                    color: "#cbd5e1",
                    callback(value) {
                      return chartSpec.indexAxis === "y"
                        ? this.getLabelForValue(value)
                        : `${value}${chartSpec.axisSuffix ?? ""}`;
                    },
                    font: { size: 11 },
                    maxTicksLimit: 6,
                  },
                },
              },
      },
      plugins: [centerTextPlugin, glowPlugin],
    });

    return () => {
      chartRef.current?.destroy();
      chartRef.current = null;
    };
  }, [chartSpec]);

  return (
    <div className={`sparkline ${chartSpec?.type === "doughnut" ? "sparkline-donut" : ""}`} aria-hidden="true">
      <canvas ref={canvasRef}></canvas>
      {chartSpec?.sideLabels && (
        <div className="donut-legend">
          {chartSpec.sideLabels.map(([label, value]) => (
            <span key={label}>
              <i></i>
              {label} {value}
            </span>
          ))}
        </div>
      )}
    </div>
  );
}
