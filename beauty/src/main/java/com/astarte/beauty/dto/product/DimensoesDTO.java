package com.astarte.beauty.dto.product;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/* RN0011 - dimensões obrigatórias: altura, largura, profundidade (cm) e peso (g) */
public record DimensoesDTO(
        @NotNull(message = "Altura é obrigatória") @Positive(message = "Altura deve ser maior que zero") Double altura,
        @NotNull(message = "Largura é obrigatória") @Positive(message = "Largura deve ser maior que zero") Double largura,
        @NotNull(message = "Profundidade é obrigatória") @Positive(message = "Profundidade deve ser maior que zero") Double profundidade,
        @NotNull(message = "Peso é obrigatório") @Positive(message = "Peso deve ser maior que zero") Double peso
) {
}
