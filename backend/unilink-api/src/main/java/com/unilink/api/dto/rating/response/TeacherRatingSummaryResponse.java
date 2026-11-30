package com.unilink.api.dto.rating.response;

import java.math.BigDecimal;
import java.util.UUID;

public record TeacherRatingSummaryResponse(
        UUID teacherId,
        BigDecimal averageRating,
        long totalRatings
) {
}
