package com.astarte.beauty.dto.product;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/* RN0011 - dados obrigatórios do produto (indicação de uso só quando aplicável).
   RN0012 - o produto pode ter mais de uma categoria.
   O preço de venda não é informado: é calculado a partir do custo e do grupo
   de precificação (RF0052/RN0013). */
public record ProductRequest(
        @NotBlank(message = "Nome é obrigatório") String nome,
        @NotBlank(message = "Marca é obrigatória") String marca,
        @NotEmpty(message = "Informe ao menos uma categoria") List<@NotBlank String> categorias,
        @NotBlank(message = "Tipo de produto é obrigatório") String tipoProduto,
        @NotBlank(message = "Fabricante é obrigatório") String fabricante,
        @NotBlank(message = "Descrição é obrigatória") String descricao,
        @NotBlank(message = "Volume é obrigatório") String volume,
        String indicacaoUso,
        @Valid @NotNull(message = "Dimensões são obrigatórias") DimensoesDTO dimensoes,
        @NotNull(message = "Grupo de precificação é obrigatório") UUID grupoPrecificacaoId,
        @NotBlank(message = "Código de barras é obrigatório") String codigoBarras,
        @NotNull(message = "Valor de custo é obrigatório") @Positive(message = "Valor de custo deve ser maior que zero") BigDecimal custo,
        String imagem
) {
}
