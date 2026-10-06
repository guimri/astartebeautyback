package com.astarte.beauty.dto.cart;

import java.math.BigDecimal;
import java.util.List;

public record CartResponse(
        List<CartItemResponse> itens,
        BigDecimal subtotal,
        int quantidadeItens,
        double pesoTotalGramas
) {
}
