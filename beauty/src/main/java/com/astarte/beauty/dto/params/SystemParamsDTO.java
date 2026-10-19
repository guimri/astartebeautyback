package com.astarte.beauty.dto.params;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

import java.math.BigDecimal;

/* Parâmetros do sistema citados no DRS: RF0013, RN0034, RN0044 e RN0072 */
public record SystemParamsDTO(
        @NotNull @PositiveOrZero BigDecimal precoMinimoInativacao,
        @NotNull @Min(value = 1, message = "O prazo de bloqueio deve ser de pelo menos 1 minuto") Integer prazoBloqueioCarrinhoMinutos,
        @NotNull @Min(value = 0, message = "O aviso não pode ser negativo") Integer avisoAntesExpiracaoMinutos,
        @NotNull @PositiveOrZero BigDecimal valorMinimoPorCartao,
        @NotNull @Min(1) @Max(24) Integer periodoAnaliseMinimoMeses,
        @NotNull @Min(1) @Max(24) Integer periodoAnaliseMaximoMeses
) {
}
