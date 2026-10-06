package com.astarte.beauty.dto.shipping;

import java.math.BigDecimal;

public record ShippingQuoteResponse(
        BigDecimal valor,
        String regiao,
        int prazoDias,
        double pesoKg
) {
}
