package com.unilink.api.dto.rating.request;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record CreateTeacherRatingRequest(

        @NotNull(message = "Informe a avaliação.")
        @DecimalMin(
                value = "1.0",
                message = "A avaliação mínima é 1."
        )
        @DecimalMax(
                value = "5.0",
                message = "A avaliação máxima é 5."
        )
        BigDecimal rating

) {
}
