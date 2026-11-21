package com.astarte.beauty.dto.chat;

import jakarta.validation.constraints.NotNull;

import java.util.List;

/* RNF0044-IA - preferências do cliente e as opções que ele pode marcar */
public record PreferenciasDTO(
        @NotNull(message = "Informe a lista de preferências.") List<String> preferencias,
        Opcoes opcoes
) {
    public record Opcoes(List<String> categorias, List<String> indicacoes) {
    }
}
