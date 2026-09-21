package com.astarte.beauty.dto.customer;

import jakarta.validation.constraints.NotBlank;

public record TelefoneDTO(
        @NotBlank(message = "Tipo do telefone é obrigatório") String tipo,
        @NotBlank(message = "DDD é obrigatório") String ddd,
        @NotBlank(message = "Número é obrigatório") String numero
) {
}