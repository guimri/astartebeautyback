package com.astarte.beauty.dto.cart;

import jakarta.validation.constraints.Min;

public record CartItemUpdateRequest(
        @Min(value = 0, message = "Quantidade não pode ser negativa") int quantidade
) {
}