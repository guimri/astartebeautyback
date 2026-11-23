package com.astarte.beauty.dto.product;

import jakarta.validation.constraints.NotBlank;

/* RN0015 / RN0017 - categoria e justificativa da inativação ou ativação manual */
public record StatusProdutoRequest(
        @NotBlank(message = "Selecione a categoria.") String categoria,
        @NotBlank(message = "Informe a justificativa.") String justificativa
) {
}
