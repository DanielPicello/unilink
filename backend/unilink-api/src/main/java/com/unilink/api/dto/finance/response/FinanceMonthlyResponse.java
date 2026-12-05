package com.unilink.api.dto.finance.response;

import java.math.BigDecimal;

public record FinanceMonthlyResponse(
        String month,
        BigDecimal expectedAmount,
        BigDecimal completedAmount,
        BigDecimal disputedAmount,
        BigDecimal trackedAmount
) {
}
