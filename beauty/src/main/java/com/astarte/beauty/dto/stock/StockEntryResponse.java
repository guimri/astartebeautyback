package com.astarte.beauty.dto.stock;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

public record StockEntryResponse(
        UUID id,
        UUID produtoId,
        int quantidade,
        BigDecimal valorCusto,
        UUID fornecedorId,
        String fornecedorNome,
        LocalDateTime dataEntrada,
        String origem,
        int estoqueAtual,
        BigDecimal precoAtual
) {
}
