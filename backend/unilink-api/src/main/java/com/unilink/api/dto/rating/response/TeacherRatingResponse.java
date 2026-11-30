package com.unilink.api.dto.rating.response;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record TeacherRatingResponse(
        UUID id,
        UUID lessonId,
        BigDecimal rating,
        Instant createdAt
) {
}
