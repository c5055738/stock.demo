export const GRADE_PRESENTATION = Object.freeze({
  MORE_STABLE: {
    label: "More Stable",
    className: "parameter-stability-badge--more-stable",
  },
  MIXED: {
    label: "Mixed",
    className: "parameter-stability-badge--mixed",
  },
  FRAGILE: {
    label: "Fragile",
    className: "parameter-stability-badge--fragile",
  },
  INSUFFICIENT: {
    label: "Insufficient Evidence",
    className: "parameter-stability-badge--insufficient",
  },
});

export const EVIDENCE_DISCLAIMER =
  "This grade describes historical parameter evidence stability, not future returns or overall investment risk.";

const ASSESSMENT_REASON_PRESENTATION = Object.freeze({
  NON_FINITE_ASSESSMENT_EVIDENCE:
    "Some assessment evidence was not finite, so the stability grade could not be evaluated reliably.",
  NON_POSITIVE_IN_SAMPLE_GROSS_RETURN:
    "The top-ranked historical combination did not produce a positive In-Sample gross total return, so the stability evidence is insufficient.",
  INSUFFICIENT_OUT_OF_SAMPLE_TRADES:
    "The top-ranked historical combination produced fewer than six completed trades in the Out-of-Sample period, so the stability evidence is insufficient.",
  PERFORMANCE_RETENTION_UNAVAILABLE:
    "Performance retention could not be calculated from the available In-Sample and Out-of-Sample evidence.",
  INSUFFICIENT_ELIGIBLE_NEIGHBORS:
    "Too few eligible nearby parameter combinations were available to assess neighborhood stability reliably.",
  SIMILAR_NEIGHBOR_PERCENTAGE_UNAVAILABLE:
    "The proportion of similar-performing nearby parameter combinations could not be calculated.",
  HOTSPOT_ASSESSMENT_UNAVAILABLE:
    "The available neighborhood evidence was insufficient to determine whether the result is an isolated hotspot.",
  ISOLATED_HOTSPOT:
    "The top-ranked historical combination appears isolated from nearby parameter combinations, indicating fragile parameter evidence.",
  NON_POSITIVE_OUT_OF_SAMPLE_GROSS_RETURN:
    "The top-ranked historical combination did not produce a positive Out-of-Sample gross total return.",
  LOW_PERFORMANCE_RETENTION:
    "Out-of-Sample performance retained only a low proportion of the In-Sample gross total return.",
  LOW_SIMILAR_NEIGHBOR_PERCENTAGE:
    "Only a low proportion of eligible nearby parameter combinations showed similar historical performance.",
  CONSISTENT_HISTORICAL_STABILITY_EVIDENCE:
    "The Out-of-Sample and nearby-parameter evidence was comparatively consistent with the In-Sample result.",
  MIXED_HISTORICAL_STABILITY_EVIDENCE:
    "Historical performance across time periods and nearby parameter combinations produced mixed stability evidence.",
});

export function formatAssessmentReason(reason) {
  if (typeof reason !== "string" || !reason.trim()) {
    return "";
  }

  if (ASSESSMENT_REASON_PRESENTATION[reason]) {
    return ASSESSMENT_REASON_PRESENTATION[reason];
  }

  if (/^[A-Z0-9_]+$/.test(reason)) {
    const readableReason = reason.toLowerCase().replaceAll("_", " ");
    return `${readableReason.charAt(0).toUpperCase()}${readableReason.slice(1)}.`;
  }

  return reason;
}
