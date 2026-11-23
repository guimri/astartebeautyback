package com.astarte.beauty.dto.product;

import java.math.BigDecimal;
import java.util.List;

/* RF0013 / RN0016 - resultado da inativação automática */
public record InativacaoAutomaticaResponse(BigDecimal precoMinimo, List<String> produtosInativados) {
}
