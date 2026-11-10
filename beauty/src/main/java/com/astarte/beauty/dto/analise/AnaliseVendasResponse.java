package com.astarte.beauty.dto.analise;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/* RF0055 / RNF0043 - histórico de vendas por categoria, agrupado por mês.
   meses: eixo X no formato "AAAA-MM", do mês da data de início ao da data de fim.
   series: uma linha por categoria, com um valor (R$) para cada mês, na mesma ordem. */
public record AnaliseVendasResponse(
        LocalDate inicio,
        LocalDate fim,
        List<String> meses,
        List<Serie> series
) {
    public record Serie(String categoria, List<BigDecimal> valores) {
    }
}
