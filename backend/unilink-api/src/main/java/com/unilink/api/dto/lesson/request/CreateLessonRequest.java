package com.unilink.api.dto.lesson.request;

import com.unilink.api.entity.TeachingMode;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;
import java.util.UUID;

public record CreateLessonRequest(
        @NotNull(message = "Selecione um professor.")
        UUID teacherId,

        @NotNull(message = "Selecione uma matéria.")
        UUID teacherSubjectId,

        @NotNull(message = "Selecione a modalidade da aula.")
        TeachingMode teachingMode,

        @NotNull(message = "Informe a data e o horário da aula.")
        Instant startsAt,

        @NotNull(message = "Informe a duração da aula.")
        @Min(value = 60, message = "A duração mínima é de 60 minutos.")
        @Max(value = 240, message = "A duração máxima é de 240 minutos.")
        Integer durationMinutes
) {
}
