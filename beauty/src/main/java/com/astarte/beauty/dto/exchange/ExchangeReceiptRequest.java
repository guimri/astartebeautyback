package com.astarte.beauty.dto.exchange;

import jakarta.validation.constraints.NotNull;

/* RF0044 - na confirmação do recebimento, o administrador informa se os itens retornam ao estoque */
public record ExchangeReceiptRequest(
        @NotNull(message = "Informe se os itens retornam ao estoque") Boolean retornarAoEstoque
) {
}
