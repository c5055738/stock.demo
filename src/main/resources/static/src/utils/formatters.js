export function formatPercentage(value) {
  return value === undefined || value === null ? "-" : `${value}%`;
}

export function formatAnalysisPercentage(value, digits = 2) {
  return typeof value === "number" && Number.isFinite(value) ? `${value.toFixed(digits)}%` : "—";
}

export function formatPercentagePoints(value, digits = 2) {
  if (typeof value !== "number" || !Number.isFinite(value)) {
    return "—";
  }

  const prefix = value > 0 ? "+" : "";
  return `${prefix}${value.toFixed(digits)} pp`;
}

export function formatFixed(value, digits = 2) {
  return typeof value === "number" ? value.toFixed(digits) : "-";
}

export function formatCompactNumber(value) {
  return typeof value === "number" ? new Intl.NumberFormat("en-US").format(value) : "-";
}

export function formatChartDate(value) {
  if (!value) {
    return "-";
  }

  const [year, month, day] = String(value).split("-");

  if (!year || !month || !day) {
    return String(value);
  }

  return `${day}/${month}/${year}`;
}

export function formatMiniChartDate(value) {
  if (!value) {
    return "";
  }

  const date = new Date(`${value}T00:00:00`);

  if (Number.isNaN(date.getTime())) {
    return String(value);
  }

  return date.toLocaleString("en-US", { month: "short", year: "2-digit" });
}
