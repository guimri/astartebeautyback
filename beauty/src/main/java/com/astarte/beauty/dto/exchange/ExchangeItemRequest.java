package com.astarte.beauty.dto.exchange;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.util.UUID;

public record ExchangeItemRequest(
        @NotNull(message = "Informe o produto a ser trocado") UUID productId,
        @NotNull(message = "Informe a quantidade") @Positive(message = "A quantidade deve ser maior que zero") Integer quantidade
) {
}
