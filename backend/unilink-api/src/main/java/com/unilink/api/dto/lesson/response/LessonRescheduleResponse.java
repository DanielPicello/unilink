
package com.unilink.api.dto.lesson.response;

import com.unilink.api.entity.LessonRescheduleStatus;

import java.time.Instant;
import java.util.UUID;

public record LessonRescheduleResponse(
        UUID id,
        UUID lessonId,
        UUID requesterId,
        Instant proposedStartsAt,
        Instant proposedEndsAt,
        Integer proposedDurationMinutes,
        LessonRescheduleStatus status,
        Instant expiresAt,
        Instant createdAt
) {
}
