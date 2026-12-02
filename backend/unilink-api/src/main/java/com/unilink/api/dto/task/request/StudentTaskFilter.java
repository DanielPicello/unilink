package com.unilink.api.dto.task.request;

import com.unilink.api.entity.StudentTaskPriority;
import com.unilink.api.entity.StudentTaskStatus;
import com.unilink.api.entity.StudentTaskType;

import java.time.Instant;
import java.util.UUID;

public record StudentTaskFilter(
        String search,
        StudentTaskType taskType,
        StudentTaskStatus status,
        StudentTaskPriority priority,
        String subject,
        UUID linkedTeacherId,
        String externalTeacherName,
        Boolean overdue,
        Boolean withoutDeadline,
        Instant dueFrom,
        Instant dueTo
) {
}
