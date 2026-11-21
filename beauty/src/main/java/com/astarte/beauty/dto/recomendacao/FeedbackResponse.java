package com.astarte.beauty.dto.recomendacao;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/* RNF0044-IA item 3 - avaliação registrada de uma resposta do chatbot */
public record FeedbackResponse(
        UUID interacaoId,
        String cliente,
        String email,
        String pergunta,
        String resposta,
        List<String> produtosSugeridos,
        boolean util,
        LocalDateTime dataAvaliacao,
        Integer modeloVersao
) {
}
