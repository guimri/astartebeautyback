package com.astarte.beauty.dto.stock;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

/* RF0051 - entrada em estoque de um produto já cadastrado.
   RN0050 - produto, quantidade, valor de custo, fornecedor e data são obrigatórios.
   RN0061 - quantidade não pode ser zero. RN0062 - todo item tem valor de custo.
   RNF0064 - não há entrada sem data. */
public record StockEntryRequest(
        @NotNull(message = "Produto é obrigatório") UUID produtoId,
        @NotNull(message = "Quantidade é obrigatória") @Positive(message = "Quantidade deve ser maior que zero") Integer quantidade,
        @NotNull(message = "Valor de custo é obrigatório") @Positive(message = "Valor de custo deve ser maior que zero") BigDecimal valorCusto,
        @NotNull(message = "Fornecedor é obrigatório") UUID fornecedorId,
        @NotNull(message = "Data de entrada é obrigatória") @PastOrPresent(message = "Data de entrada não pode ser futura") LocalDate dataEntrada
) {
}
