package com.astarte.beauty.dto.chat;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/* RNF0044-IA itens 1 e 2 - resposta do chatbot */
public record ChatResponse(
        UUID interacaoId,
        String resposta,
        String alertaSeguranca, // orientação de segurança quando o pedido envolve risco; null se não houver
        List<ProdutoSugerido> produtos,
        List<String> preferenciasSalvas,
        Integer modeloVersao,
        String modeloIa
) {
    public record ProdutoSugerido(UUID id, String nome, BigDecimal preco, List<String> categorias) {
    }
}
