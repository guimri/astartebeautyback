package com.astarte.beauty.dto.order;

import com.astarte.beauty.dto.cupom.CupomResponse;
import com.astarte.beauty.model.enums.OrderStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public record OrderResponse(
        UUID id,
        String numero,
        List<OrderItemResponse> itens,
        EnderecoSnapshotResponse enderecoEntrega,
        BigDecimal subtotal,
        BigDecimal frete,
        BigDecimal total,
        List<CupomAplicadoResponse> cupons,
        List<CartaoAplicadoResponse> cartoes,
        CupomResponse cupomTrocaGerado, // RN0036
        OrderStatus status,
        LocalDateTime dataCriacao,
        List<HistoricoStatusResponse> historico,
        AutorizacaoResponse autorizacao, // RN0037/RN0038 - vazio enquanto EM PROCESSAMENTO
        UUID clienteId,
        String clienteNome,
        String clienteEmail
) {
}
