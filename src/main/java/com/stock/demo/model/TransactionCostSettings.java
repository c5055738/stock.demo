package com.stock.demo.model;

public record TransactionCostSettings(int commissionBpsPerSide, int slippageBpsPerSide) {

    public static final TransactionCostSettings ZERO = new TransactionCostSettings(0, 0);

    public TransactionCostSettings {
        if (commissionBpsPerSide < 0) {
            throw new IllegalArgumentException("commissionBps must be greater than or equal to 0.");
        }
        if (slippageBpsPerSide < 0) {
            throw new IllegalArgumentException("slippageBps must be greater than or equal to 0.");
        }
        if ((long) commissionBpsPerSide + slippageBpsPerSide >= 10_000) {
            throw new IllegalArgumentException("commissionBps plus slippageBps must be less than 10000.");
        }
    }

    public int totalCostBpsPerSide() {
        return commissionBpsPerSide + slippageBpsPerSide;
    }

    public int roundTripCostBps() {
        return totalCostBpsPerSide() * 2;
    }

    public double costRatePerSide() {
        return totalCostBpsPerSide() / 10_000.0;
    }
}
