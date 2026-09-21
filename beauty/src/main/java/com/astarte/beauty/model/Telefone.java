package com.astarte.beauty.model;

import jakarta.persistence.Embeddable;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/* RN0026 - telefone composto por tipo, DDD e número */
@Embeddable
@Getter @Setter @NoArgsConstructor @AllArgsConstructor
public class Telefone {
    private String tipo;
    private String ddd;
    private String numero;
}
