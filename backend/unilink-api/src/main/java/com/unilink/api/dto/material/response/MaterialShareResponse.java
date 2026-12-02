package com.unilink.api.dto.material.response;

import java.time.Instant;
import java.util.UUID;

public record MaterialShareResponse(
        UUID id,
        UUID fileId,
        String originalFilename,
        String contentType,
        long sizeBytes,
        UUID teacherId,
        String teacherName,
        UUID studentId,
        String studentName,
        UUID teacherSubjectId,
        String subjectName,
        UUID sentByUserId,
        String note,
        UUID replyToId,
        Instant createdAt
) {
}
