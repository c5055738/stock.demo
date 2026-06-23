package com.stock.demo.model;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

public class Trade {

    private final LocalDate buyDate;
    private final LocalDate sellDate;
    private final double buyPrice;
    private final double sellPrice;
    private final double returnPercentage;
    private final long holdingDays;

    public Trade(LocalDate buyDate, LocalDate sellDate, double buyPrice, double sellPrice) {
        this.buyDate = buyDate;
        this.sellDate = sellDate;
        this.buyPrice = buyPrice;
        this.sellPrice = sellPrice;
        this.returnPercentage = ((sellPrice - buyPrice) / buyPrice) * 100;
        this.holdingDays = ChronoUnit.DAYS.between(buyDate, sellDate);
    }

    public LocalDate getBuyDate() {
        return buyDate;
    }

    public LocalDate getSellDate() {
        return sellDate;
    }

    public double getBuyPrice() {
        return buyPrice;
    }

    public double getSellPrice() {
        return sellPrice;
    }

    public double getReturnPercentage() {
        return returnPercentage;
    }

    public long getHoldingDays() {
        return holdingDays;
    }
}