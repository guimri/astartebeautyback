package com.astarte.beauty.dto.recomendacao;

import java.util.List;
import java.util.UUID;

/* RNF0044-IA item 1 - recomendações do modelo treinado para um cliente */
public record RankingClienteResponse(
        UUID clienteId,
        String nome,
        String email,
        List<String> preferencias,
        List<String> comprou,
        List<ProdutoPontuado> recomendacoes
) {
    public record ProdutoPontuado(UUID produtoId, String nome, List<String> categorias, double pontuacao) {
    }
}
