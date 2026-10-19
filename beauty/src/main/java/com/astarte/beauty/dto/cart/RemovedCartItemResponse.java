package com.astarte.beauty.dto.cart;

import com.astarte.beauty.model.enums.MotivoRemocao;

import java.time.LocalDateTime;
import java.util.UUID;

/* RNF0042 - item retirado do carrinho, que continua visível ao cliente */
public record RemovedCartItemResponse(
        UUID productId,
        String nome,
        int quantidade,
        MotivoRemocao motivo,
        LocalDateTime data
) {
}
