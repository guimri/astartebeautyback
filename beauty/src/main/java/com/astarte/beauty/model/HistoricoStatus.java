package com.astarte.beauty.model;

import com.astarte.beauty.model.enums.OrderStatus;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Embeddable;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/* Um item da trilha de status do pedido (usada em @ElementCollection) */
@Getter @Setter @NoArgsConstructor @Embeddable @AllArgsConstructor
public class HistoricoStatus {

    @Enumerated(EnumType.STRING)
    private OrderStatus status;

    private LocalDateTime data;
    private String responsavel;
}
