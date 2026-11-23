package com.astarte.beauty.dto.product;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/* RF0014 - alteração do cadastro do produto (RN0011 - mesmos dados obrigatórios
   do cadastro). RN0014 - o valor de venda pode ser alterado; abaixo da margem do
   grupo de precificação exige a autorização de um gerente de vendas. */
public record ProductUpdateRequest(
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
        @NotNull(message = "Valor de venda é obrigatório") @Positive(message = "Valor de venda deve ser maior que zero") BigDecimal preco,
        boolean autorizadoPorGerente,
        String imagem
) {
}
