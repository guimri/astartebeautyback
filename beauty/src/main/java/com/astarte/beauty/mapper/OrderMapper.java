package com.astarte.beauty.mapper;

import com.astarte.beauty.dto.cupom.CupomResponse;
import com.astarte.beauty.dto.order.*;
import com.astarte.beauty.model.Autorizacao;
import com.astarte.beauty.model.Customer;
import com.astarte.beauty.model.EnderecoSnapshot;
import com.astarte.beauty.model.Order;
import com.astarte.beauty.repository.CupomRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

/* Monta a resposta do pedido, usada pelo cliente (RF0025), pelo checkout
   (RF0038), pelo painel de vendas (RF0039/RF0040) e pelas trocas (RF0041). */
@Component
@RequiredArgsConstructor
public class OrderMapper {

    private final CupomRepository cupomRepository;

    public OrderResponse toResponse(Order order) {
        List<OrderItemResponse> itens = order.getItens().stream()
                .map(i -> new OrderItemResponse(i.getProductId(), i.getNome(), i.getMarca(), List.copyOf(i.getCategorias()),
                        i.getPrecoUnitario(), i.getQuantidade(), i.getQuantidadeTrocada()))
                .toList();

        List<CupomAplicadoResponse> cupons = order.getCupons().stream()
                .map(c -> new CupomAplicadoResponse(c.getCupomId(), c.getCodigo(), c.getTipo(), c.getValor()))
                .toList();

        List<CartaoAplicadoResponse> cartoes = order.getCartoes().stream()
                .map(c -> new CartaoAplicadoResponse(c.getCartaoId(), c.getBandeira(), c.getUltimosDigitos(), c.getValor()))
                .toList();

        EnderecoSnapshot e = order.getEnderecoEntrega();
        EnderecoSnapshotResponse endereco = new EnderecoSnapshotResponse(
                e.getNomeEndereco(), e.getTipoResidencia(), e.getTipoLogradouro(), e.getLogradouro(),
                e.getNumero(), e.getBairro(), e.getCep(), e.getCidade(), e.getEstado(), e.getPais()
        );

        CupomResponse cupomTroca = order.getCupomTrocaGeradoId() == null ? null
                : cupomRepository.findById(order.getCupomTrocaGeradoId())
                .map(c -> new CupomResponse(c.getId(), c.getTipo(), c.getCodigo(), c.getValor(), c.getValidade()))
                .orElse(null);

        Autorizacao a = order.getAutorizacao();
        AutorizacaoResponse autorizacao = a == null || a.getAprovado() == null ? null
                : new AutorizacaoResponse(a.getAprovado(), a.getMensagem(), a.getData());

        Customer cliente = order.getCustomer();

        return new OrderResponse(
                order.getId(), order.getNumero(), itens, endereco,
                order.getSubtotal(), order.getFrete(), order.getTotal(),
                cupons, cartoes, cupomTroca,
                order.getStatus(), order.getDataCriacao(),
                order.getHistorico().stream()
                        .map(h -> new HistoricoStatusResponse(h.getStatus(), h.getData(), h.getResponsavel()))
                        .toList(),
                autorizacao,
                cliente.getId(), cliente.getNome(), cliente.getEmail()
        );
    }
}
