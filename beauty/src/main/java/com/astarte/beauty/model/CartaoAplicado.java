package com.astarte.beauty.model;

import jakarta.persistence.Embeddable;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.UUID;

/* RN0034/RN0035 - cartão efetivamente usado no pagamento (parcial ou total) */
@Embeddable
@Getter @Setter @NoArgsConstructor @AllArgsConstructor
public class CartaoAplicado {
    private UUID cartaoId;
    private String bandeira;
    private String ultimosDigitos;
    private BigDecimal valor;
}
