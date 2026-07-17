package com.stock.demo.model;

import java.time.LocalDate;

public record MarketPricePoint(LocalDate date,
                               double open,
                               double high,
                               double low,
                               double close) {
}
