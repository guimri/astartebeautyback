package com.astarte.beauty.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.UUID;

/* Parâmetros de sistema citados no DRS: RF0013, RN0044, RN0034, RN0072.
   Espera-se uma única linha na tabela (padrão "singleton row"). */
@Entity
@Table(name = "system_params")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor
public class SystemParams {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private BigDecimal precoMinimoInativacao; // RF0013

    @Column(nullable = false)
    private int prazoBloqueioCarrinhoMinutos; // RN0044

    @Column(nullable = false)
    private int avisoAntesExpiracaoMinutos; // RN0044

    @Column(nullable = false)
    private BigDecimal valorMinimoPorCartao; // RN0034

    @Column(nullable = false)
    private int periodoAnaliseMinimoMeses; // RN0072

    @Column(nullable = false)
    private int periodoAnaliseMaximoMeses; // RN0072
}
