package com.astarte.beauty.dto.order;

import com.astarte.beauty.model.enums.TipoCupom;

import java.math.BigDecimal;
import java.util.UUID;

public record CupomAplicadoResponse(UUID cupomId, String codigo, TipoCupom tipo, BigDecimal valor) {
}