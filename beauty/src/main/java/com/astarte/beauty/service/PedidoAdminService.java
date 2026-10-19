package com.astarte.beauty.service;

import com.astarte.beauty.dto.order.OrderResponse;
import com.astarte.beauty.exception.BusinessException;
import com.astarte.beauty.exception.ResourceNotFoundException;
import com.astarte.beauty.mapper.OrderMapper;
import com.astarte.beauty.model.Order;
import com.astarte.beauty.model.enums.OperacaoLog;
import com.astarte.beauty.model.enums.OrderStatus;
import com.astarte.beauty.repository.OrderRepository;
import com.astarte.beauty.security.UsuarioAtual;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/* Gestão das vendas pelo administrador.
   RF0039 / RN0039 - vendas APROVADA selecionadas para entrega passam a EM TRANSPORTE.
   RF0040 / RN0040 - vendas EM TRANSPORTE com entrega confirmada passam a ENTREGUE. */
@Service
@RequiredArgsConstructor
public class PedidoAdminService {

    private final OrderRepository orderRepository;
    private final OrderMapper orderMapper;
    private final NotificationService notificationService;
    private final LogService logService;

    @Transactional(readOnly = true)
    public List<OrderResponse> listar(OrderStatus status) {
        List<Order> pedidos = status == null
                ? orderRepository.findAllByOrderByDataCriacaoDesc()
                : orderRepository.findByStatusOrderByDataCriacaoDesc(status);
        return pedidos.stream().map(orderMapper::toResponse).toList();
    }

    @Transactional
    public OrderResponse despachar(UUID pedidoId) {
        return alterar(pedidoId, OrderStatus.APROVADA, OrderStatus.EM_TRANSPORTE,
                "Somente vendas com status APROVADA podem ser despachadas para entrega.",
                "Sua compra foi despachada e está a caminho do endereço de entrega.");
    }

    @Transactional
    public OrderResponse confirmarEntrega(UUID pedidoId) {
        return alterar(pedidoId, OrderStatus.EM_TRANSPORTE, OrderStatus.ENTREGUE,
                "Somente vendas com status EM TRANSPORTE podem ter a entrega confirmada.",
                "Sua compra foi entregue. Se precisar, você pode solicitar a troca de itens em \"Meus pedidos\".");
    }

    private OrderResponse alterar(UUID pedidoId, OrderStatus esperado, OrderStatus novo, String erro, String mensagem) {
        Order order = orderRepository.findById(pedidoId)
                .orElseThrow(() -> new ResourceNotFoundException("Pedido não encontrado."));
        if (order.getStatus() != esperado) {
            throw new BusinessException(erro + " O pedido " + order.getNumero() + " está " + order.getStatus().name().replace('_', ' ') + ".");
        }

        StatusPedido.alterar(order, novo, UsuarioAtual.identificacao());
        Order salvo = orderRepository.save(order);

        notificationService.notificar(order.getCustomer(),
                "Compra " + order.getNumero() + ": " + novo.name().replace('_', ' '), mensagem);
        logService.registrar("Order", OperacaoLog.ALTERACAO,
                "Alteração de status da compra " + order.getNumero() + " para " + novo,
                Map.of("id", order.getId(), "statusAnterior", esperado, "status", novo));

        return orderMapper.toResponse(salvo);
    }
}
