package com.astarte.beauty.service;

import com.astarte.beauty.dto.exchange.ExchangeCreateRequest;
import com.astarte.beauty.dto.exchange.ExchangeItemRequest;
import com.astarte.beauty.dto.exchange.ExchangeResponse;
import com.astarte.beauty.exception.BusinessException;
import com.astarte.beauty.exception.ResourceNotFoundException;
import com.astarte.beauty.model.*;
import com.astarte.beauty.model.enums.ExchangeStatus;
import com.astarte.beauty.model.enums.OperacaoLog;
import com.astarte.beauty.model.enums.OrderStatus;
import com.astarte.beauty.repository.*;
import com.astarte.beauty.security.UsuarioAtual;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;

/* Trocas.
   RF0041 / RN0043 - o cliente solicita a troca de itens de uma compra ENTREGUE.
   RN0041 - todo pedido de troca nasce EM TROCA; se cobre a compra inteira, a
            própria compra passa a EM TROCA.
   RF0043 - o administrador visualiza os pedidos de troca.
   RF0042 / RN0046 - o administrador autoriza (TROCA AUTORIZADA) e o cliente é
            notificado. A negação (TROCA NEGADA) desfaz a solicitação.
   RF0044 / RN0042 - na confirmação do recebimento o administrador informa se
            os itens retornam ao estoque; a troca passa a TROCADO.
   RF0054 - reentrada dos itens em estoque.
   RF0045 - geração do cupom de troca, disponibilizado ao cliente. O valor é o
            dos itens trocados (preço pago x quantidade), sem o frete. */
@Service
@RequiredArgsConstructor
public class ExchangeService {

    private final ExchangeRequestRepository exchangeRepository;
    private final OrderRepository orderRepository;
    private final ProductRepository productRepository;
    private final StockEntryRepository stockEntryRepository;
    private final CupomRepository cupomRepository;
    private final CupomService cupomService;
    private final NotificationService notificationService;
    private final LogService logService;

    @Transactional
    public ExchangeResponse solicitar(UUID clienteId, UUID pedidoId, ExchangeCreateRequest request) {
        Order order = orderRepository.findById(pedidoId)
                .filter(o -> o.getCustomer().getId().equals(clienteId))
                .orElseThrow(() -> new ResourceNotFoundException("Pedido não encontrado para este cliente."));

        if (order.getStatus() != OrderStatus.ENTREGUE) {
            throw new BusinessException("Somente compras com status ENTREGUE podem receber solicitação de troca. "
                    + "O pedido " + order.getNumero() + " está " + order.getStatus().name().replace('_', ' ') + ".");
        }

        /* soma pedidos repetidos do mesmo produto na mesma solicitação */
        Map<UUID, Integer> solicitado = new LinkedHashMap<>();
        for (ExchangeItemRequest item : request.itens()) {
            solicitado.merge(item.productId(), item.quantidade(), Integer::sum);
        }

        ExchangeRequest troca = new ExchangeRequest();
        troca.setNumero(CodigoSequencial.proximo("TRC", exchangeRepository.findMaxNumero()));
        troca.setOrder(order);
        troca.setCustomer(order.getCustomer());
        troca.setStatus(ExchangeStatus.EM_TROCA);
        troca.setDataSolicitacao(LocalDateTime.now());
        troca.setItens(new ArrayList<>());

        BigDecimal valor = BigDecimal.ZERO;
        for (Map.Entry<UUID, Integer> pedido : solicitado.entrySet()) {
            OrderItem itemPedido = order.getItens().stream()
                    .filter(i -> i.getProductId().equals(pedido.getKey()))
                    .findFirst()
                    .orElseThrow(() -> new BusinessException("O produto informado não faz parte desta compra."));

            int disponivel = itemPedido.getQuantidade() - itemPedido.getQuantidadeTrocada();
            if (pedido.getValue() > disponivel) {
                throw new BusinessException(itemPedido.getNome() + ": é possível trocar no máximo "
                        + disponivel + " unidade(s) deste item.");
            }

            itemPedido.setQuantidadeTrocada(itemPedido.getQuantidadeTrocada() + pedido.getValue());
            troca.getItens().add(new ExchangeItem(null, troca, itemPedido.getProductId(), itemPedido.getNome(),
                    pedido.getValue(), itemPedido.getPrecoUnitario()));
            valor = valor.add(itemPedido.getPrecoUnitario().multiply(BigDecimal.valueOf(pedido.getValue())));
        }

        troca.setValor(valor);
        troca.setCompraCompleta(order.getItens().stream().allMatch(i -> i.getQuantidadeTrocada() >= i.getQuantidade()));

        if (troca.isCompraCompleta()) {
            StatusPedido.alterar(order, OrderStatus.EM_TROCA, UsuarioAtual.identificacao()); // RN0041
        }
        orderRepository.save(order);
        ExchangeRequest salva = exchangeRepository.save(troca);

        notificationService.notificar(order.getCustomer(), "Pedido de troca " + salva.getNumero() + " registrado",
                "Sua solicitação de troca da compra " + order.getNumero() + " foi registrada com status EM TROCA. "
                        + "Aguarde a autorização.");
        logService.registrar("ExchangeRequest", OperacaoLog.INSERCAO,
                "Pedido de troca " + salva.getNumero() + " da compra " + order.getNumero(),
                Map.of("id", salva.getId(), "pedido", order.getNumero(), "valor", salva.getValor(),
                        "compraCompleta", salva.isCompraCompleta(), "itens", solicitado.toString()));

        return toResponse(salva);
    }

    @Transactional(readOnly = true)
    public List<ExchangeResponse> listarDoCliente(UUID clienteId) {
        return exchangeRepository.findByCustomerIdOrderByDataSolicitacaoDesc(clienteId).stream().map(this::toResponse).toList();
    }

    /* RF0043 */
    @Transactional(readOnly = true)
    public List<ExchangeResponse> listar(ExchangeStatus status) {
        List<ExchangeRequest> trocas = status == null
                ? exchangeRepository.findAllByOrderByDataSolicitacaoDesc()
                : exchangeRepository.findByStatusInOrderByDataSolicitacaoDesc(List.of(status));
        return trocas.stream().map(this::toResponse).toList();
    }

    /* RF0042 / RN0046 */
    @Transactional
    public ExchangeResponse avaliar(UUID trocaId, boolean autorizar) {
        ExchangeRequest troca = buscar(trocaId);
        if (troca.getStatus() != ExchangeStatus.EM_TROCA) {
            throw new BusinessException("Somente pedidos de troca com status EM TROCA podem ser autorizados ou negados.");
        }

        Order order = troca.getOrder();
        String responsavel = UsuarioAtual.identificacao();
        troca.setDataAvaliacao(LocalDateTime.now());

        if (autorizar) {
            troca.setStatus(ExchangeStatus.TROCA_AUTORIZADA);
            if (troca.isCompraCompleta()) {
                StatusPedido.alterar(order, OrderStatus.TROCA_AUTORIZADA, responsavel);
            }
            notificationService.notificar(troca.getCustomer(), "Troca " + troca.getNumero() + " autorizada",
                    "Sua solicitação de troca foi autorizada. Envie os itens para que possamos confirmar o recebimento "
                            + "e gerar o seu cupom de troca.");
        } else {
            troca.setStatus(ExchangeStatus.TROCA_NEGADA);
            /* desfaz a solicitação: os itens voltam a poder ser trocados */
            for (ExchangeItem item : troca.getItens()) {
                order.getItens().stream().filter(i -> i.getProductId().equals(item.getProductId())).findFirst()
                        .ifPresent(i -> i.setQuantidadeTrocada(Math.max(0, i.getQuantidadeTrocada() - item.getQuantidade())));
            }
            if (troca.isCompraCompleta()) {
                StatusPedido.alterar(order, OrderStatus.ENTREGUE, responsavel);
            }
            notificationService.notificar(troca.getCustomer(), "Troca " + troca.getNumero() + " negada",
                    "Sua solicitação de troca da compra " + order.getNumero() + " não foi autorizada.");
        }

        orderRepository.save(order);
        ExchangeRequest salva = exchangeRepository.save(troca);
        logService.registrar("ExchangeRequest", OperacaoLog.ALTERACAO,
                (autorizar ? "Autorização" : "Negação") + " do pedido de troca " + troca.getNumero(),
                Map.of("id", troca.getId(), "status", troca.getStatus()));
        return toResponse(salva);
    }

    /* RF0044, RN0042, RF0054, RF0045 */
    @Transactional
    public ExchangeResponse confirmarRecebimento(UUID trocaId, boolean retornarAoEstoque) {
        ExchangeRequest troca = buscar(trocaId);
        if (troca.getStatus() != ExchangeStatus.TROCA_AUTORIZADA) {
            throw new BusinessException("Só é possível confirmar o recebimento de trocas com status TROCA AUTORIZADA.");
        }

        Order order = troca.getOrder();
        troca.setStatus(ExchangeStatus.TROCADO);
        troca.setDataRecebimento(LocalDateTime.now());
        troca.setRetornouEstoque(retornarAoEstoque);
        if (troca.isCompraCompleta()) {
            StatusPedido.alterar(order, OrderStatus.TROCADO, UsuarioAtual.identificacao());
            orderRepository.save(order);
        }

        if (retornarAoEstoque) {
            for (ExchangeItem item : troca.getItens()) {
                productRepository.findById(item.getProductId()).ifPresent(product -> {
                    product.setEstoque(product.getEstoque() + item.getQuantidade());
                    productRepository.save(product);
                    stockEntryRepository.save(new StockEntry(null, product, item.getQuantidade(), product.getCusto(),
                            null, LocalDateTime.now(), "TROCA"));
                });
            }
        }

        Cupom cupom = cupomService.gerarCupomTroca(troca.getCustomer(), troca.getValor(), "TROCA",
                "Cupom de troca gerado pelo recebimento da troca " + troca.getNumero());
        troca.setCupomGeradoId(cupom.getId());
        ExchangeRequest salva = exchangeRepository.save(troca);

        notificationService.notificar(troca.getCustomer(), "Cupom de troca " + cupom.getCodigo() + " disponível",
                "Recebemos os itens da troca " + troca.getNumero() + ". O cupom " + cupom.getCodigo() + " no valor de R$ "
                        + cupom.getValor().setScale(2).toPlainString().replace('.', ',')
                        + " já está disponível para suas próximas compras.");
        logService.registrar("ExchangeRequest", OperacaoLog.ALTERACAO,
                "Recebimento dos itens da troca " + troca.getNumero(),
                Map.of("id", troca.getId(), "status", troca.getStatus(), "retornouEstoque", retornarAoEstoque,
                        "cupom", cupom.getCodigo()));
        return toResponse(salva);
    }

    private ExchangeRequest buscar(UUID trocaId) {
        return exchangeRepository.findById(trocaId)
                .orElseThrow(() -> new ResourceNotFoundException("Pedido de troca não encontrado."));
    }

    private ExchangeResponse toResponse(ExchangeRequest t) {
        var cupom = t.getCupomGeradoId() == null ? null
                : cupomRepository.findById(t.getCupomGeradoId()).map(cupomService::toResponse).orElse(null);
        return new ExchangeResponse(
                t.getId(), t.getNumero(), t.getOrder().getId(), t.getOrder().getNumero(),
                t.getCustomer().getId(), t.getCustomer().getNome(),
                t.getItens().stream()
                        .map(i -> new ExchangeResponse.Item(i.getProductId(), i.getNome(), i.getQuantidade(), i.getPrecoUnitario()))
                        .toList(),
                t.getValor(), t.isCompraCompleta(), t.getStatus(), t.getDataSolicitacao(),
                t.getDataAvaliacao(), t.getDataRecebimento(), t.getRetornouEstoque(), cupom);
    }
}
