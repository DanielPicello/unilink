package com.unilink.api.dto.task.request;

import com.unilink.api.entity.StudentTaskPriority;
import com.unilink.api.entity.StudentTaskType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.UUID;

public record UpdateStudentTaskRequest(

        @NotBlank(message = "Informe o título da tarefa.")
        @Size(max = 180, message = "O título deve ter no máximo 180 caracteres.")
        String title,

        String description,

        @NotNull(message = "Selecione o tipo da tarefa.")
        StudentTaskType taskType,

        StudentTaskPriority priority,

        @Size(max = 120, message = "A matéria deve ter no máximo 120 caracteres.")
        String subjectName,

        UUID linkedTeacherId,

        @Size(max = 150, message = "O nome do professor deve ter no máximo 150 caracteres.")
        String externalTeacherName,

        Instant dueAt
) {
}
