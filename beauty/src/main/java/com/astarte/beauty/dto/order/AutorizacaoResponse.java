package com.astarte.beauty.dto.order;

import java.time.LocalDateTime;

/* RN0037/RN0038 - resultado da validação da forma de pagamento */
public record AutorizacaoResponse(boolean aprovado, String mensagem, LocalDateTime data) {
}
