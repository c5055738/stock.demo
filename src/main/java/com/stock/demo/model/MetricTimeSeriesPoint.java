package com.stock.demo.model;

import java.time.LocalDate;

public record MetricTimeSeriesPoint(LocalDate date, double value) {
}
