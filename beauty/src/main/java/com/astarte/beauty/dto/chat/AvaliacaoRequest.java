package com.astarte.beauty.dto.chat;

import jakarta.validation.constraints.NotNull;

/* RNF0044-IA item 3 - avaliação da resposta pelo cliente */
public record AvaliacaoRequest(@NotNull(message = "Informe se a resposta foi útil.") Boolean util) {
}
