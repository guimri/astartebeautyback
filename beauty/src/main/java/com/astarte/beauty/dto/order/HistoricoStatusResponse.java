package com.astarte.beauty.dto.order;

import com.astarte.beauty.model.enums.OrderStatus;

import java.time.LocalDateTime;

public record HistoricoStatusResponse(OrderStatus status, LocalDateTime data, String responsavel) {
}
