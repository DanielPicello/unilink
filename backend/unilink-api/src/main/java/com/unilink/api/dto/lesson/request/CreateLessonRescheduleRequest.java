package com.unilink.api.dto.lesson.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;

public record CreateLessonRescheduleRequest(

        @NotNull(message = "Informe o novo horário da aula.")
        Instant proposedStartsAt,

        @NotNull(message = "Informe a nova duração da aula.")
        @Min(value = 60, message = "A duração mínima é de 60 minutos.")
        @Max(value = 240, message = "A duração máxima é de 240 minutos.")
        Integer proposedDurationMinutes

) {
}
