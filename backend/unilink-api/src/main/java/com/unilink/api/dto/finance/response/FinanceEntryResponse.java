package com.unilink.api.dto.finance.response;

import com.unilink.api.entity.LessonStatus;
import com.unilink.api.entity.FinanceCategory;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record FinanceEntryResponse(
        UUID lessonId,
        UUID counterpartId,
        String counterpartName,
        String subjectName,
        String teachingMode,
        Instant startsAt,
        int durationMinutes,
        BigDecimal hourlyRate,
        BigDecimal totalPrice,
        LessonStatus status,
        FinanceCategory category
) {
}
