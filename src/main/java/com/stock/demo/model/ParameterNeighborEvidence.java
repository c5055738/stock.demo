package com.stock.demo.model;

public record ParameterNeighborEvidence(
        ParameterCandidateEvaluation candidate,
        int shortPeriodDistance,
        int longPeriodDistance,
        boolean eligible,
        boolean similar
) {

    public ParameterNeighborEvidence {
        if (candidate == null) {
            throw new IllegalArgumentException("Neighbor candidate must not be null.");
        }
        if (shortPeriodDistance < 0 || shortPeriodDistance > 2
                || longPeriodDistance < 0 || longPeriodDistance > 2) {
            throw new IllegalArgumentException("Neighbor period distances must be between 0 and 2.");
        }
        if (shortPeriodDistance == 0 && longPeriodDistance == 0) {
            throw new IllegalArgumentException("Neighbor evidence must not represent the center pair.");
        }
        if (eligible != (candidate.numberOfTrades() >= 6)) {
            throw new IllegalArgumentException("Neighbor eligibility must match the completed-trade threshold.");
        }
        if (similar && !eligible) {
            throw new IllegalArgumentException("An ineligible neighbor cannot be similar.");
        }
        if (similar && candidate.grossTotalReturn() <= 0) {
            throw new IllegalArgumentException("A similar neighbor must have positive Gross Total Return.");
        }
    }
}
