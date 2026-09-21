package com.astarte.beauty.model;

import com.astarte.beauty.model.enums.TipoCupom;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.UUID;

/* RF0037/RN0036 - cupom efetivamente aplicado em um pedido */
@Embeddable
@Getter @Setter @NoArgsConstructor @AllArgsConstructor
public class CupomAplicado {
    private UUID cupomId;
    private String codigo;

    @Enumerated(EnumType.STRING)
    private TipoCupom tipo;

    private BigDecimal valor;
}