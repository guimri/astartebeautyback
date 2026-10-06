package com.astarte.beauty.dto.cupom;

import com.astarte.beauty.model.enums.TipoCupom;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

public record CupomResponse(
        UUID id,
        TipoCupom tipo,
        String codigo,
        BigDecimal valor,
        LocalDateTime validade
) {
}