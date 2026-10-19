package com.astarte.beauty.service;

import com.astarte.beauty.dto.cupom.CupomResponse;
import com.astarte.beauty.exception.BusinessException;
import com.astarte.beauty.model.Cupom;
import com.astarte.beauty.model.Customer;
import com.astarte.beauty.model.enums.OperacaoLog;
import com.astarte.beauty.model.enums.TipoCupom;
import com.astarte.beauty.repository.CupomRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/* RF0036/RF0037 (listar/selecionar cupom válido), RN0033, RN0036. A validação
   completa da forma de pagamento após a finalização (RN0037) fica fora do
   escopo desta entrega - aqui só garantimos que o cupom pertence ao cliente,
   ainda não foi usado e está dentro da validade. */
@Service
@RequiredArgsConstructor
public class CupomService {

    private final CupomRepository cupomRepository;
    private final LogService logService;

    @Transactional(readOnly = true)
    public List<CupomResponse> listarDisponiveis(UUID clienteId) {
        return validosDoCliente(clienteId).stream().map(this::toResponse).toList();
    }

    public List<Cupom> buscarSelecionados(UUID clienteId, List<UUID> cupomIds) {
        if (cupomIds == null || cupomIds.isEmpty()) {
            return List.of();
        }

        List<Cupom> cupons = validosDoCliente(clienteId).stream()
                .filter(c -> cupomIds.contains(c.getId()))
                .toList();

        if (cupons.size() != cupomIds.stream().distinct().count()) {
            throw new BusinessException("Um ou mais cupons informados são inválidos, já foram usados, estão vencidos ou não pertencem a este cliente.");
        }

        return cupons;
    }

    /* RN0033 - apenas um cupom promocional por compra */
    public void validarApenasUmPromocional(List<Cupom> cupons) {
        long promocionais = cupons.stream().filter(c -> c.getTipo() == TipoCupom.PROMOCIONAL).count();
        if (promocionais > 1) {
            throw new BusinessException("Apenas um cupom promocional pode ser utilizado por compra.");
        }
    }

    /* RN0036 - não permite o uso de cupons que superem a compra desnecessariamente:
       se dá para tirar algum cupom e ainda assim cobrir o total, ele é dispensável */
    public void validarSemCuponsDesnecessarios(BigDecimal total, List<Cupom> cupons) {
        BigDecimal soma = somar(cupons);

        if (soma.compareTo(total) <= 0 || cupons.size() <= 1) {
            return;
        }

        cupons.stream()
                .filter(c -> soma.subtract(c.getValor()).compareTo(total) >= 0)
                .findFirst()
                .ifPresent(dispensavel -> {
                    throw new BusinessException(
                            "O cupom " + dispensavel.getCodigo() + " é desnecessário para esta compra. Remova-o para prosseguir."
                    );
                });
    }

    public BigDecimal somar(List<Cupom> cupons) {
        return cupons.stream().map(Cupom::getValor).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public void marcarComoUsados(List<Cupom> cupons, String numeroPedido) {
        if (cupons.isEmpty()) {
            return;
        }
        cupons.forEach(c -> c.setUsado(true));
        cupomRepository.saveAll(cupons);
        logService.registrar("Cupom", OperacaoLog.ALTERACAO, "Cupons utilizados no pedido " + numeroPedido,
                cupons.stream().map(c -> Map.of("id", c.getId(), "codigo", c.getCodigo(), "valor", c.getValor())).toList());
    }

    /* RN0036 - o excedente dos cupons vira um novo cupom de troca para o cliente */
    public Cupom gerarCupomTroco(Customer customer, BigDecimal valor, String numeroPedido) {
        return gerarCupomTroca(customer, valor, "TROCO", "Cupom de troca gerado pelo excedente do pedido " + numeroPedido);
    }

    /* RN0036 (excedente dos cupons) e RF0045 (recebimento dos itens trocados):
       cupom de troca disponibilizado ao cliente para compras futuras */
    public Cupom gerarCupomTroca(Customer customer, BigDecimal valor, String prefixo, String descricao) {
        Cupom cupom = new Cupom();
        cupom.setCustomer(customer);
        cupom.setTipo(TipoCupom.TROCA);
        cupom.setCodigo(prefixo + "-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        cupom.setValor(valor);
        cupom.setUsado(false);
        cupom.setDataGeracao(LocalDateTime.now());
        cupom.setValidade(LocalDateTime.now().plusYears(1));

        Cupom salvo = cupomRepository.save(cupom);
        logService.registrar("Cupom", OperacaoLog.INSERCAO, descricao,
                Map.of("id", salvo.getId(), "codigo", salvo.getCodigo(), "valor", salvo.getValor()));
        return salvo;
    }

    public CupomResponse toResponse(Cupom c) {
        return new CupomResponse(c.getId(), c.getTipo(), c.getCodigo(), c.getValor(), c.getValidade());
    }

    private List<Cupom> validosDoCliente(UUID clienteId) {
        return cupomRepository.findByCustomerIdAndUsadoFalseAndValidadeGreaterThanEqualOrderByValorDesc(
                clienteId, LocalDateTime.now());
    }
}
