package com.unilink.api.dto.task.response;

import java.math.BigDecimal;

public record StudentTaskSummaryResponse(
        long totalTasks,
        long todoTasks,
        long inProgressTasks,
        long completedTasks,
        long overdueTasks,
        PeriodProgress weekly,
        PeriodProgress monthly
) {

    public record PeriodProgress(
            long totalTasks,
            long completedTasks,
            BigDecimal completionPercentage
    ) {
    }
}
