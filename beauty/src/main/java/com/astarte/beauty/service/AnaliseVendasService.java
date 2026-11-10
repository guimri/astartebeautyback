package com.astarte.beauty.service;

import com.astarte.beauty.dto.analise.AnaliseVendasResponse;
import com.astarte.beauty.exception.BusinessException;
import com.astarte.beauty.model.SystemParams;
import com.astarte.beauty.model.enums.OrderStatus;
import com.astarte.beauty.repository.AnaliseVendasRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/* RF0055 / RF0056 / RF0057 - histórico de vendas por categoria em um período.
   RN0071 - agrupamento por mês; RN0072 - período de 1 a 24 meses (parâmetros do sistema);
   RN0073 - mês sem vendas vale R$ 0,00, mantendo a linha contínua.

   Critérios da atividade definidos pelo professor (valem para todos os grupos):
   - somente compras com status ENTREGUE entram no cálculo. O RN0074 do DRS também
     considera APROVADA e EM TRANSPORTE; prevalece o critério da atividade;
   - a medida é o valor total das vendas em reais;
   - a compra entra no mês da data da compra (decisão do grupo), passando a contar
     quando chega a ENTREGUE. */
@Service
@RequiredArgsConstructor
public class AnaliseVendasService {

    static final OrderStatus STATUS_CONTABILIZADO = OrderStatus.ENTREGUE;

    private final AnaliseVendasRepository repository;
    private final SystemParamsService systemParamsService;

    @Transactional(readOnly = true)
    public AnaliseVendasResponse consultar(LocalDate inicio, LocalDate fim, List<String> categorias) {
        List<String> selecionadas = categoriasSelecionadas(categorias);
        validarPeriodo(inicio, fim);

        List<String> meses = new ArrayList<>();
        for (YearMonth mes = YearMonth.from(inicio); !mes.isAfter(YearMonth.from(fim)); mes = mes.plusMonths(1)) {
            meses.add(mes.toString());
        }

        Map<String, Map<String, BigDecimal>> totais = new HashMap<>();
        for (AnaliseVendasRepository.TotalMensal t : repository.totaisPorMes(inicio, fim, selecionadas, STATUS_CONTABILIZADO)) {
            totais.computeIfAbsent(t.categoria(), c -> new HashMap<>()).put(t.mes(), t.total());
        }

        List<AnaliseVendasResponse.Serie> series = selecionadas.stream()
                .map(categoria -> new AnaliseVendasResponse.Serie(categoria, meses.stream()
                        .map(mes -> totais.getOrDefault(categoria, Map.of()).getOrDefault(mes, BigDecimal.ZERO))
                        .toList()))
                .toList();

        return new AnaliseVendasResponse(inicio, fim, meses, series);
    }

    @Transactional(readOnly = true)
    public List<String> categorias() {
        return repository.categorias();
    }

    /* RF0057 - uma ou mais categorias, sem repetição */
    private List<String> categoriasSelecionadas(List<String> categorias) {
        List<String> selecionadas = categorias == null ? List.of() : categorias.stream()
                .filter(c -> c != null && !c.isBlank())
                .map(String::trim)
                .distinct()
                .toList();
        if (selecionadas.isEmpty()) {
            throw new BusinessException("Selecione ao menos uma categoria de produtos para a análise.");
        }
        return selecionadas;
    }

    /* RF0056 / RN0072 */
    private void validarPeriodo(LocalDate inicio, LocalDate fim) {
        if (inicio == null || fim == null) {
            throw new BusinessException("Informe a data de início e a data de fim do período.");
        }
        if (fim.isBefore(inicio)) {
            throw new BusinessException("A data de fim não pode ser anterior à data de início.");
        }

        SystemParams params = systemParamsService.atual();
        long meses = YearMonth.from(inicio).until(YearMonth.from(fim), java.time.temporal.ChronoUnit.MONTHS) + 1;
        if (meses < params.getPeriodoAnaliseMinimoMeses()) {
            throw new BusinessException("O período de análise deve ter no mínimo "
                    + params.getPeriodoAnaliseMinimoMeses() + " mês(es).");
        }
        if (meses > params.getPeriodoAnaliseMaximoMeses()) {
            throw new BusinessException("O período de análise deve ter no máximo "
                    + params.getPeriodoAnaliseMaximoMeses() + " meses.");
        }
    }
}
