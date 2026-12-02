package com.unilink.api.dto.material.response;

import java.util.UUID;

public record MaterialEligibleStudentResponse(
        UUID studentId,
        String studentName,
        UUID teacherSubjectId,
        String subjectName
) {
}
