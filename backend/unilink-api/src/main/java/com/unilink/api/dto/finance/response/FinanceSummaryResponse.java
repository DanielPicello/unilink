package com.unilink.api.dto.finance.response;

import java.util.List;

public record FinanceSummaryResponse(
        String currency,
        String referenceMonth,
        FinanceTotalsResponse selectedMonth,
        FinanceTotalsResponse allTime,
        List<FinanceMonthlyResponse> lastSixMonths
) {
}
