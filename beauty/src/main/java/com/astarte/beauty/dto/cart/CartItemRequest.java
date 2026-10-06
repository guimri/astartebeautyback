package com.astarte.beauty.dto.cart;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record CartItemRequest(
        @NotNull(message = "Produto é obrigatório") UUID productId,
        @Min(value = 1, message = "Quantidade deve ser maior que zero") int quantidade
) {
}