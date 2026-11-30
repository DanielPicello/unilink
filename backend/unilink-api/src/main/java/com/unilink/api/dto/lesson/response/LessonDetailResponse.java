package com.unilink.api.dto.lesson.response;

import com.unilink.api.entity.LessonStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record LessonDetailResponse(
        UUID id,
        UUID studentId,
        String studentName,
        UUID teacherId,
        String teacherName,
        UUID teacherSubjectId,
        String subjectName,
        String teachingMode,
        Instant startsAt,
        Instant endsAt,
        int durationMinutes,
        BigDecimal hourlyRate,
        BigDecimal totalPrice,
        LessonStatus status,
        Instant expiresAt,
        Instant confirmedAt,
        Instant rejectedAt,
        Instant cancelledAt,
        Instant completedAt,
        UUID completionRequestedBy,
        UUID cancelledBy,
        Instant createdAt,
        Instant updatedAt
) {
}
