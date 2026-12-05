package com.unilink.api.dto.finance.response;

import java.math.BigDecimal;

public record FinanceTotalsResponse(
        BigDecimal expectedAmount,
        BigDecimal completedAmount,
        BigDecimal disputedAmount,
        BigDecimal trackedAmount,
        long expectedLessons,
        long completedLessons,
        long disputedLessons
) {
}
