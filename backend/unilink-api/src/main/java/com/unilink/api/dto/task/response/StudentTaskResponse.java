package com.unilink.api.dto.task.response;

import com.unilink.api.entity.StudentTaskPriority;
import com.unilink.api.entity.StudentTaskStatus;
import com.unilink.api.entity.StudentTaskType;

import java.time.Instant;
import java.util.UUID;

public record StudentTaskResponse(
        UUID id,
        String title,
        String description,
        StudentTaskType taskType,
        StudentTaskStatus status,
        StudentTaskPriority priority,
        String subjectName,
        UUID linkedTeacherId,
        String linkedTeacherName,
        String externalTeacherName,
        Instant dueAt,
        Instant completedAt,
        Instant createdAt,
        Instant updatedAt
) {
}
