package com.unilink.api.dto.material.response;

import java.util.UUID;

public record MaterialEligibleTeacherResponse(
        UUID teacherId,
        String teacherName,
        UUID teacherSubjectId,
        String subjectName
) {
}
