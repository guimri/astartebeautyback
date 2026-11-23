package com.astarte.beauty.dto.product;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/* RF0011 a RF0016 - produto visto pela administração: além dos dados do
   catálogo, traz o valor de custo, a margem do grupo de precificação
   (RF0052/RN0013) e o motivo da última ativação ou inativação (RN0015 a RN0017). */
public record ProductAdminResponse(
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
        double margemGrupo,
        String codigoBarras,
        BigDecimal custo,
        BigDecimal preco,
        BigDecimal precoMinimoMargem,
        int estoque,
        int reservado,
        int disponivel,
        boolean ativo,
        String imagem,
        MotivoStatusDTO motivoStatus
) {
    public record MotivoStatusDTO(String operacao, String categoria, String justificativa, LocalDateTime data,
                                  boolean automatico) {
    }
}
