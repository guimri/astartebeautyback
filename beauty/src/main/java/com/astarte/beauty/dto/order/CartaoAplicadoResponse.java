package com.astarte.beauty.dto.order;

import java.math.BigDecimal;
import java.util.UUID;

public record CartaoAplicadoResponse(UUID cartaoId, String bandeira, String ultimosDigitos, BigDecimal valor) {
}
