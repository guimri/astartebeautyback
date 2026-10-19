package com.astarte.beauty.dto.exchange;

import com.astarte.beauty.dto.cupom.CupomResponse;
import com.astarte.beauty.model.enums.ExchangeStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public record ExchangeResponse(
        UUID id,
        String numero,
        UUID pedidoId,
        String pedidoNumero,
        UUID clienteId,
        String clienteNome,
        List<Item> itens,
        BigDecimal valor,
        boolean compraCompleta,
        ExchangeStatus status,
        LocalDateTime dataSolicitacao,
        LocalDateTime dataAvaliacao,
        LocalDateTime dataRecebimento,
        Boolean retornouEstoque,
        CupomResponse cupomGerado // RF0045
) {
    public record Item(UUID productId, String nome, int quantidade, BigDecimal precoUnitario) {
    }
}
