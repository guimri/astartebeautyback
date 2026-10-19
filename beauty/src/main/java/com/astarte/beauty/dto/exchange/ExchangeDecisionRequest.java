package com.astarte.beauty.dto.exchange;

import jakarta.validation.constraints.NotNull;

/* RF0042 - autorizar (TROCA AUTORIZADA) ou negar (TROCA NEGADA) o pedido de troca */
public record ExchangeDecisionRequest(@NotNull(message = "Informe se a troca é autorizada") Boolean autorizar) {
}
