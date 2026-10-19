package com.astarte.beauty.dto.cart;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record CartResponse(
        List<CartItemResponse> itens,
        BigDecimal subtotal,
        int quantidadeItens,
        double pesoTotalGramas,
        LocalDateTime expiraEm, // RN0044 - fim do bloqueio, contado a partir do último item incluído
        int prazoBloqueioMinutos,
        List<RemovedCartItemResponse> removidos, // RNF0042
        List<String> avisos // RN0032 - mudanças de disponibilidade aplicadas nesta consulta
) {
}
