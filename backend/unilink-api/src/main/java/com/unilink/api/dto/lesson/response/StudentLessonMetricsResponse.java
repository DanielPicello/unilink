package com.unilink.api.dto.lesson.response;

import java.math.BigDecimal;

public record StudentLessonMetricsResponse(
        long lessonsThisMonth,
        BigDecimal totalCompletedHours,
        long upcomingLessons,
        BigDecimal completedLessonsValue
) {
}
