package com.astarte.beauty.service;

import com.astarte.beauty.model.*;
import com.astarte.beauty.model.enums.OperacaoLog;
import com.astarte.beauty.model.enums.OrderStatus;
import com.astarte.beauty.repository.CupomRepository;
import com.astarte.beauty.repository.OrderRepository;
import com.astarte.beauty.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/* RN0037 - após a finalização, a forma de pagamento é validada: validade e
   veracidade dos cupons usados e aceite da operadora do cartão.
   RN0038 - validada com sucesso, a compra passa a APROVADA; caso contrário,
   REPROVADA.
   RF0053 / RN0028 - só a compra efetivada (APROVADA) dá baixa no estoque; os
   itens de uma compra reprovada são desbloqueados e mantidos em estoque.

   A operadora é simulada (o DRS não define integração real): aprova todos os
   cartões, exceto os de final configurado em astarte.operadora.finais-recusados
   (cartões de teste que sempre recusam, para demonstrar a REPROVADA). */
@Service
@RequiredArgsConstructor
public class ValidacaoPagamentoService {

    static final String RESPONSAVEL = "Operadora de cartão (simulada)";

    private final OrderRepository orderRepository;
    private final CupomRepository cupomRepository;
    private final ProductRepository productRepository;
    private final NotificationService notificationService;
    private final LogService logService;

    @Value("${astarte.operadora.finais-recusados:0002}")
    private List<String> finaisRecusados;

    @Transactional
    public void validar(UUID pedidoId) {
        Order order = orderRepository.findById(pedidoId).orElse(null);
        if (order == null || order.getStatus() != OrderStatus.EM_PROCESSAMENTO) {
            return;
        }

        String recusa = validarCupons(order);
        if (recusa == null) {
            recusa = validarCartoes(order);
        }
        boolean aprovado = recusa == null;
        String mensagem = aprovado
                ? (order.getCartoes().isEmpty() ? "Pagamento validado integralmente com cupons."
                : "Pagamento autorizado pela operadora de cartão de crédito.")
                : recusa;

        order.setAutorizacao(new Autorizacao(aprovado, mensagem, LocalDateTime.now()));
        StatusPedido.alterar(order, aprovado ? OrderStatus.APROVADA : OrderStatus.REPROVADA, RESPONSAVEL);
        atualizarEstoque(order, aprovado);
        orderRepository.save(order);

        notificationService.notificar(order.getCustomer(),
                "Compra " + order.getNumero() + (aprovado ? " aprovada" : " reprovada"),
                aprovado ? "O pagamento da sua compra foi aprovado. Agora é só aguardar o envio."
                        : "O pagamento da sua compra não foi aprovado: " + mensagem);

        logService.registrar("Order", OperacaoLog.ALTERACAO,
                "Validação do pagamento da compra " + order.getNumero() + ": " + order.getStatus(),
                Map.of("id", order.getId(), "status", order.getStatus(), "mensagem", mensagem));
    }

    /* RN0037 - validade e veracidade: o cupom existe, pertence ao cliente, foi
       marcado como usado nesta compra e estava dentro da validade na data dela */
    private String validarCupons(Order order) {
        for (CupomAplicado aplicado : order.getCupons()) {
            Cupom cupom = cupomRepository.findById(aplicado.getCupomId()).orElse(null);
            if (cupom == null || !cupom.getCustomer().getId().equals(order.getCustomer().getId())) {
                return "Cupom " + aplicado.getCodigo() + " não é válido para este cliente.";
            }
            if (!cupom.isUsado() || cupom.getValor().compareTo(aplicado.getValor()) != 0) {
                return "Cupom " + aplicado.getCodigo() + " não confere com o registrado.";
            }
            if (cupom.getValidade().isBefore(order.getDataCriacao())) {
                return "Cupom " + aplicado.getCodigo() + " estava vencido na data da compra.";
            }
        }
        return null;
    }

    /* RN0037 - aceite da operadora para cada cartão usado */
    private String validarCartoes(Order order) {
        for (CartaoAplicado cartao : order.getCartoes()) {
            if (finaisRecusados.contains(cartao.getUltimosDigitos())) {
                return "Operadora recusou a transação no cartão final " + cartao.getUltimosDigitos() + ".";
            }
        }
        return null;
    }

    private void atualizarEstoque(Order order, boolean aprovado) {
        for (OrderItem item : order.getItens()) {
            productRepository.findById(item.getProductId()).ifPresent(product -> {
                product.setReservado(Math.max(0, product.getReservado() - item.getQuantidade()));
                if (aprovado) {
                    product.setEstoque(Math.max(0, product.getEstoque() - item.getQuantidade())); // RF0053
                }
                productRepository.save(product);
            });
        }
    }
}
