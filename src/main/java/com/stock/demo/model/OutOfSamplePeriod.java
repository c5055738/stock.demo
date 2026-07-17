package com.stock.demo.model;

import java.time.LocalDate;

public record OutOfSamplePeriod(
        LocalDate startDate,
        LocalDate endDate,
        int marketDayCount,
        OutOfSampleMetrics metrics
) {
}
