package com.astarte.beauty.service;

import com.astarte.beauty.dto.params.SystemParamsDTO;
import com.astarte.beauty.exception.BusinessException;
import com.astarte.beauty.model.SystemParams;
import com.astarte.beauty.model.enums.OperacaoLog;
import com.astarte.beauty.repository.SystemParamsRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

/* Parâmetros do sistema (linha única). Os valores iniciais são os mesmos do
   protótipo do frontend (models/DomainData.ts). */
@Service
@RequiredArgsConstructor
public class SystemParamsService {

    private final SystemParamsRepository repository;
    private final LogService logService;

    @Transactional
    public SystemParams atual() {
        return repository.findAll().stream().findFirst().orElseGet(() -> repository.save(new SystemParams(
                null, BigDecimal.valueOf(25), 30, 5, BigDecimal.valueOf(10), 1, 24)));
    }

    @Transactional
    public SystemParamsDTO consultar() {
        return toDTO(atual());
    }

    @Transactional
    public SystemParamsDTO alterar(SystemParamsDTO dto) {
        if (dto.avisoAntesExpiracaoMinutos() >= dto.prazoBloqueioCarrinhoMinutos()) {
            throw new BusinessException("O aviso de expiração precisa ser menor que o prazo de bloqueio do carrinho.");
        }
        if (dto.periodoAnaliseMinimoMeses() > dto.periodoAnaliseMaximoMeses()) {
            throw new BusinessException("O período mínimo de análise não pode ser maior que o máximo.");
        }
        SystemParams p = atual();
        p.setPrecoMinimoInativacao(dto.precoMinimoInativacao());
        p.setPrazoBloqueioCarrinhoMinutos(dto.prazoBloqueioCarrinhoMinutos());
        p.setAvisoAntesExpiracaoMinutos(dto.avisoAntesExpiracaoMinutos());
        p.setValorMinimoPorCartao(dto.valorMinimoPorCartao());
        p.setPeriodoAnaliseMinimoMeses(dto.periodoAnaliseMinimoMeses());
        p.setPeriodoAnaliseMaximoMeses(dto.periodoAnaliseMaximoMeses());
        SystemParams salvo = repository.save(p);
        logService.registrar("SystemParams", OperacaoLog.ALTERACAO, "Alteração dos parâmetros do sistema", toDTO(salvo));
        return toDTO(salvo);
    }

    private SystemParamsDTO toDTO(SystemParams p) {
        return new SystemParamsDTO(p.getPrecoMinimoInativacao(), p.getPrazoBloqueioCarrinhoMinutos(),
                p.getAvisoAntesExpiracaoMinutos(), p.getValorMinimoPorCartao(),
                p.getPeriodoAnaliseMinimoMeses(), p.getPeriodoAnaliseMaximoMeses());
    }
}
