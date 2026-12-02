package com.unilink.api.dto.material.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.UUID;

public record SendMaterialRequest(

        UUID teacherId,

        @NotNull(message = "Selecione uma matéria.")
        UUID teacherSubjectId,

        @Size(
                max = 100,
                message = "Selecione no máximo 100 alunos por envio."
        )
        List<UUID> studentIds,

        @Size(
                max = 1000,
                message = "A observação deve ter no máximo 1000 caracteres."
        )
        String note,

        UUID replyToId
) {
}
