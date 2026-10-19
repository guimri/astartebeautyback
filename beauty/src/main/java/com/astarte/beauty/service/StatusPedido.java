package com.astarte.beauty.service;

import com.astarte.beauty.model.HistoricoStatus;
import com.astarte.beauty.model.Order;
import com.astarte.beauty.model.enums.OrderStatus;

import java.time.LocalDateTime;
import java.util.ArrayList;

/* Toda mudança de status da compra fica registrada no histórico do pedido,
   com data, hora e responsável (RF0038 a RF0044, RN0038 a RN0042). */
final class StatusPedido {

    private StatusPedido() {
    }

    static void alterar(Order order, OrderStatus novoStatus, String responsavel) {
        order.setStatus(novoStatus);
        if (order.getHistorico() == null) {
            order.setHistorico(new ArrayList<>());
        }
        order.getHistorico().add(new HistoricoStatus(novoStatus, LocalDateTime.now(), responsavel));
    }
}
