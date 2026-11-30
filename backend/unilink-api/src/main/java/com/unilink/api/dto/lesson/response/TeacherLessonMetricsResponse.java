package com.unilink.api.dto.lesson.response;

import java.math.BigDecimal;

public record TeacherLessonMetricsResponse(
        long lessonsThisMonth,
        BigDecimal averageRating,
        BigDecimal returningStudentsPercentage,
        BigDecimal totalCompletedHours
) {
}
