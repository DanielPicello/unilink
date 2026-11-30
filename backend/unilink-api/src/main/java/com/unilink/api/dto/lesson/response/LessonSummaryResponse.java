package com.unilink.api.dto.lesson.response;

import com.unilink.api.entity.Lesson;
import com.unilink.api.entity.LessonStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record LessonSummaryResponse(
        UUID id,
        UUID studentId,
        String studentName,
        UUID teacherId,
        String teacherName,
        String subjectName,
        String teachingMode,
        Instant startsAt,
        Instant endsAt,
        Integer durationMinutes,
        BigDecimal hourlyRate,
        BigDecimal totalPrice,
        LessonStatus status,
        Instant expiresAt,
        UUID completionRequestedById
) {

    public static LessonSummaryResponse from(
            Lesson lesson,
            String studentName,
            String teacherName
    ) {

        UUID completionRequestedById =
                lesson.getCompletionRequestedBy() == null
                        ? null
                        : lesson.getCompletionRequestedBy().getId();

        return new LessonSummaryResponse(
                lesson.getId(),

                lesson.getStudent().getId(),
                studentName,

                lesson.getTeacher().getId(),
                teacherName,

                lesson.getSubjectName(),
                lesson.getTeachingMode(),

                lesson.getStartsAt(),
                lesson.getEndsAt(),
                lesson.getDurationMinutes(),

                lesson.getHourlyRate(),
                lesson.getTotalPrice(),

                lesson.getStatus(),
                lesson.getExpiresAt(),

                completionRequestedById
        );
    }
}
