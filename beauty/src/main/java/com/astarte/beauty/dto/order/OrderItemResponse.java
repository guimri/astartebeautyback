package com.astarte.beauty.dto.order;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record OrderItemResponse(
        UUID productId,
        String nome,
        String marca,
        List<String> categorias,
        BigDecimal precoUnitario,
        int quantidade
) {
}
