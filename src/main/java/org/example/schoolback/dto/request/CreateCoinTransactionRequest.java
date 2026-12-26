package org.example.schoolback.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/** Запрос на начисление коинов ученику. */
public record CreateCoinTransactionRequest(
        @NotNull(message = "Укажите идентификатор ученика")
        @Positive(message = "Идентификатор ученика должен быть положительным")
        Long studentId,

        @NotNull(message = "Укажите количество коинов")
        @Positive(message = "Количество коинов должно быть больше нуля")
        Long amount,

        @NotBlank(message = "Укажите описание начисления")
        @Size(max = 500, message = "Описание начисления должно содержать не более {max} символов")
        String description
) {
}
