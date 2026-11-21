package com.astarte.beauty.dto.chat;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.List;

/* RNF0044-IA item 2 - mensagem do cliente ao chatbot, com as últimas
   mensagens da conversa para a IA manter o contexto */
public record ChatRequest(
        @NotBlank(message = "Digite uma mensagem.") @Size(max = 500, message = "A mensagem deve ter no máximo 500 caracteres.")
        String mensagem,
        @Valid List<MensagemAnterior> historico
) {
    public record MensagemAnterior(@NotBlank String autor, @NotBlank @Size(max = 4000) String texto) {
    }
}
