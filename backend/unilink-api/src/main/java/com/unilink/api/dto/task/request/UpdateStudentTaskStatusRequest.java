package com.unilink.api.dto.task.request;

import com.unilink.api.entity.StudentTaskStatus;
import jakarta.validation.constraints.NotNull;

public record UpdateStudentTaskStatusRequest(

        @NotNull(message = "Informe o status da tarefa.")
        StudentTaskStatus status

) {
}
