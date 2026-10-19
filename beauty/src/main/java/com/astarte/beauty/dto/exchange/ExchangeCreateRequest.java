package com.astarte.beauty.dto.exchange;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;

import java.util.List;

/* RF0041 - itens (e quantidades) da compra que o cliente quer trocar */
public record ExchangeCreateRequest(
        @NotEmpty(message = "Selecione ao menos um item para troca") @Valid List<ExchangeItemRequest> itens
) {
}
