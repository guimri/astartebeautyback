package com.astarte.beauty.dto.product;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/* Não expõe o valor de custo - o catálogo é público.
   disponivel = estoque - reservado em carrinhos (RN0031). */
public record ProductResponse(
        UUID id,
        String codigo,
        String nome,
        String marca,
        List<String> categorias,
        String tipoProduto,
        String fabricante,
        String descricao,
        String volume,
        String indicacaoUso,
        DimensoesDTO dimensoes,
        UUID grupoPrecificacaoId,
        String grupoPrecificacaoNome,
        String codigoBarras,
        BigDecimal preco,
        int estoque,
        int disponivel,
        boolean ativo,
        String imagem
) {
}
