package com.astarte.beauty.dto.cart;

import java.math.BigDecimal;
import java.util.UUID;

public record CartItemResponse(
        UUID productId,
        String nome,
        String marca,
        String imagem,
        BigDecimal precoUnitario,
        int quantidade,
        BigDecimal subtotal
) {
}