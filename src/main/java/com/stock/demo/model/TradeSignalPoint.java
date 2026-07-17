package com.stock.demo.model;

import java.time.LocalDate;

public record TradeSignalPoint(LocalDate date, double price, SignalType type) {

    public enum SignalType {
        BUY,
        SELL
    }
}
