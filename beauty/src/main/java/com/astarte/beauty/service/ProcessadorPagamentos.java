package com.astarte.beauty.service;

import com.astarte.beauty.model.Order;
import com.astarte.beauty.model.enums.OrderStatus;
import com.astarte.beauty.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

/* RN0037 - "após a finalização da compra a forma de pagamento deve ser
   validada". A compra finalizada fica EM PROCESSAMENTO (RF0038) e, depois de
   alguns segundos, esta tarefa valida o pagamento de cada uma (uma transação
   por pedido, para que uma falha não afete as demais). */
@Slf4j
@Component
@RequiredArgsConstructor
public class ProcessadorPagamentos {

    private final OrderRepository orderRepository;
    private final ValidacaoPagamentoService validacaoPagamentoService;

    @Value("${astarte.pagamento.atraso-validacao-segundos:15}")
    private long atrasoSegundos;

    @Scheduled(fixedDelayString = "${astarte.pagamento.intervalo-ms:5000}", initialDelay = 10000)
    public void processarPendentes() {
        List<Order> pendentes = orderRepository.findByStatusAndDataCriacaoBefore(
                OrderStatus.EM_PROCESSAMENTO, LocalDateTime.now().minusSeconds(atrasoSegundos));

        for (Order order : pendentes) {
            try {
                validacaoPagamentoService.validar(order.getId());
            } catch (Exception e) {
                log.warn("Falha ao validar o pagamento do pedido {}: {}", order.getNumero(), e.getMessage());
            }
        }
    }
}
