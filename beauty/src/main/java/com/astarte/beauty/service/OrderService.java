package com.astarte.beauty.service;

import com.astarte.beauty.dto.address.AddressRequest;
import com.astarte.beauty.dto.cart.CartResponse;
import com.astarte.beauty.dto.order.*;
import com.astarte.beauty.dto.shipping.ShippingQuoteResponse;
import com.astarte.beauty.exception.BusinessException;
import com.astarte.beauty.exception.ResourceNotFoundException;
import com.astarte.beauty.model.*;
import com.astarte.beauty.model.enums.OperacaoLog;
import com.astarte.beauty.model.enums.OrderStatus;
import com.astarte.beauty.model.enums.TipoEndereco;
import com.astarte.beauty.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class OrderService {

    private static final BigDecimal VALOR_MINIMO_POR_CARTAO = BigDecimal.valueOf(10); // RN0034
    private static final BigDecimal EPSILON = BigDecimal.valueOf(0.01);

    /* endereço resolvido para a compra: a cópia que vai no pedido e o CEP usado no frete */
    private record EnderecoResolvido(EnderecoSnapshot snapshot, String cep, UUID enderecoCadastradoId) {
    }

    private final OrderRepository orderRepository;
    private final CustomerRepository customerRepository;
    private final AddressRepository addressRepository;
    private final CreditCardRepository creditCardRepository;
    private final CartItemRepository cartItemRepository;
    private final CupomRepository cupomRepository;
    private final CartService cartService;
    private final ShippingService shippingService;
    private final CupomService cupomService;
    private final AddressService addressService;
    private final CreditCardService creditCardService;
    private final LogService logService;

    /* RF0025 - transações do cliente, mais recentes primeiro */
    @Transactional(readOnly = true)
    public List<OrderResponse> listar(UUID clienteId) {
        buscarCustomer(clienteId);
        return orderRepository.findByCustomerIdOrderByDataCriacaoDesc(clienteId).stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public OrderResponse buscarPorId(UUID clienteId, UUID pedidoId) {
        Order order = buscarOrderDoCliente(clienteId, pedidoId);
        return toResponse(order);
    }

    /* RF0033, RF0038 - finalização da compra. Tudo acontece numa única
       transação: se alguma regra falhar, nem o pedido nem o endereço/cartão
       novos (RF0035/RF0036) ficam gravados. */
    @Transactional
    public OrderResponse finalizar(UUID clienteId, CheckoutRequest request) {
        Customer customer = buscarCustomer(clienteId);

        List<CartItem> itensCarrinho = cartItemRepository.findByCustomerId(clienteId);
        if (itensCarrinho.isEmpty()) {
            throw new BusinessException("O carrinho está vazio.");
        }

        EnderecoResolvido endereco = resolverEndereco(clienteId, request);

        CartResponse carrinho = cartService.listar(clienteId);
        BigDecimal subtotal = carrinho.subtotal();

        /* RF0034 - frete calculado no servidor, nunca recebido do cliente */
        ShippingQuoteResponse frete = shippingService.calcularPorCep(clienteId, endereco.cep());
        BigDecimal total = subtotal.add(frete.valor()).setScale(2, RoundingMode.HALF_UP);

        /* RF0037, RN0033, RN0036 */
        List<Cupom> cuponsSelecionados = cupomService.buscarSelecionados(clienteId, request.cupomIds());
        cupomService.validarApenasUmPromocional(cuponsSelecionados);
        cupomService.validarSemCuponsDesnecessarios(total, cuponsSelecionados);

        /* RN0035 - os cupons são sempre considerados pelo valor máximo; o cartão paga só o que sobrar */
        BigDecimal somaCupons = cupomService.somar(cuponsSelecionados);
        BigDecimal restante = total.subtract(somaCupons).max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);

        List<CardAllocationRequest> alocacoes = request.alocacoesCartao() == null ? List.of() : request.alocacoesCartao();
        validarAlocacoesCartao(alocacoes, restante, !cuponsSelecionados.isEmpty());

        List<CartaoAplicado> cartoesAplicados = new ArrayList<>();
        for (CardAllocationRequest alocacao : alocacoes) {
            cartoesAplicados.add(resolverCartao(clienteId, alocacao));
        }

        Order order = new Order();
        order.setNumero(gerarNumero());
        order.setCustomer(customer);
        order.setItens(new ArrayList<>());
        order.setEnderecoEntrega(endereco.snapshot());
        order.setSubtotal(subtotal);
        order.setFrete(frete.valor());
        order.setTotal(total);
        order.setCupons(cuponsSelecionados.stream()
                .map(c -> new CupomAplicado(c.getId(), c.getCodigo(), c.getTipo(), c.getValor()))
                .toList());
        order.setCartoes(cartoesAplicados);
        order.setStatus(OrderStatus.EM_PROCESSAMENTO); // RF0038
        order.setDataCriacao(LocalDateTime.now());
        order.setHistorico(List.of(new HistoricoStatus(OrderStatus.EM_PROCESSAMENTO, LocalDateTime.now(), customer.getEmail())));

        for (CartItem itemCarrinho : itensCarrinho) {
            Product product = itemCarrinho.getProduct();
            OrderItem orderItem = new OrderItem();
            orderItem.setOrder(order);
            orderItem.setProductId(product.getId());
            orderItem.setNome(product.getNome());
            orderItem.setMarca(product.getMarca());
            orderItem.setCategorias(new ArrayList<>(product.getCategorias())); // cópia: coleções não podem ser compartilhadas entre entidades
            orderItem.setPrecoUnitario(product.getPreco());
            orderItem.setQuantidade(itemCarrinho.getQuantidade());
            orderItem.setQuantidadeTrocada(0);
            order.getItens().add(orderItem);
        }

        /* RN0036 - excedente dos cupons gera um novo cupom de troca */
        BigDecimal troco = somaCupons.subtract(total).max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);
        if (troco.compareTo(BigDecimal.ZERO) > 0) {
            Cupom cupomTroco = cupomService.gerarCupomTroco(customer, troco, order.getNumero());
            order.setCupomTrocaGeradoId(cupomTroco.getId());
        }

        orderRepository.save(order);

        cupomService.marcarComoUsados(cuponsSelecionados, order.getNumero());

        /* o carrinho é esvaziado, mas o "reservado" do produto permanece:
           a baixa de estoque de verdade (RF0053) é fase futura */
        cartItemRepository.deleteByCustomerId(clienteId);

        Map<String, Object> dadosLog = new HashMap<>();
        dadosLog.put("id", order.getId());
        dadosLog.put("numero", order.getNumero());
        dadosLog.put("subtotal", order.getSubtotal());
        dadosLog.put("frete", order.getFrete());
        dadosLog.put("total", order.getTotal());
        dadosLog.put("status", order.getStatus());
        dadosLog.put("enderecoCadastradoId", endereco.enderecoCadastradoId());
        dadosLog.put("cupons", order.getCupons().stream().map(CupomAplicado::getCodigo).toList());
        dadosLog.put("cartoes", cartoesAplicados.stream()
                .map(c -> Map.of("bandeira", c.getBandeira(), "final", c.getUltimosDigitos(), "valor", c.getValor()))
                .toList());
        logService.registrar("Order", OperacaoLog.INSERCAO, "Finalização da compra " + order.getNumero(), dadosLog);

        return toResponse(order);
    }

    /* RF0035, RN0023 - endereço existente ou novo. O novo endereço é validado
       pela RN0023 no DTO e só é incorporado ao perfil se o cliente pedir.
       Exatamente um dos dois deve ser informado. */
    private EnderecoResolvido resolverEndereco(UUID clienteId, CheckoutRequest request) {
        if (request.enderecoId() != null && request.novoEndereco() != null) {
            throw new BusinessException("Informe um endereço existente OU um novo endereço, não os dois.");
        }

        AddressRequest novo = request.novoEndereco();
        if (novo != null) {
            if (!novo.tipos().contains(TipoEndereco.ENTREGA)) {
                throw new BusinessException("O novo endereço precisa ser marcado como endereço de entrega.");
            }
            if (request.deveIncorporarEndereco()) {
                Address salvo = addressService.adicionarEntidade(clienteId, novo);
                return new EnderecoResolvido(toSnapshot(salvo), salvo.getCep(), salvo.getId());
            }
            EnderecoSnapshot snapshot = new EnderecoSnapshot(
                    novo.nomeEndereco(), novo.tipoResidencia(), novo.tipoLogradouro(), novo.logradouro(),
                    novo.numero(), novo.bairro(), novo.cep(), novo.cidade(), novo.estado(), novo.pais(),
                    novo.observacoes()
            );
            return new EnderecoResolvido(snapshot, novo.cep(), null);
        }

        if (request.enderecoId() == null) {
            throw new BusinessException("Informe um endereço de entrega existente ou um novo endereço.");
        }

        Address endereco = addressRepository.findById(request.enderecoId())
                .orElseThrow(() -> new ResourceNotFoundException("Endereço não encontrado."));
        if (!endereco.getCustomer().getId().equals(clienteId)) {
            throw new ResourceNotFoundException("Endereço não encontrado para este cliente.");
        }
        if (!endereco.getTipos().contains(TipoEndereco.ENTREGA)) {
            throw new BusinessException("O endereço selecionado não está marcado como endereço de entrega.");
        }
        return new EnderecoResolvido(toSnapshot(endereco), endereco.getCep(), endereco.getId());
    }

    /* RF0036, RN0024/RN0025 - cartão existente ou novo. O novo cartão é validado
       (composição no DTO, bandeira no CreditCardService) e só é incorporado ao
       perfil se o cliente pedir. Exatamente um dos dois deve ser informado. */
    private CartaoAplicado resolverCartao(UUID clienteId, CardAllocationRequest alocacao) {
        if (alocacao.cartaoId() != null && alocacao.novoCartao() != null) {
            throw new BusinessException("Informe um cartão existente OU um novo cartão, não os dois.");
        }

        if (alocacao.novoCartao() != null) {
            if (alocacao.deveIncorporar()) {
                CreditCard salvo = creditCardService.adicionarEntidade(clienteId, alocacao.novoCartao());
                return toCartaoAplicado(salvo.getId(), salvo.getBandeira(), salvo.getNumero(), alocacao.valor());
            }
            String bandeira = creditCardService.validarBandeira(alocacao.novoCartao().bandeira());
            return toCartaoAplicado(null, bandeira, alocacao.novoCartao().numero(), alocacao.valor());
        }

        if (alocacao.cartaoId() == null) {
            throw new BusinessException("Informe um cartão existente ou um novo cartão para cada alocação.");
        }

        CreditCard cartao = creditCardRepository.findById(alocacao.cartaoId())
                .filter(c -> c.getCustomer().getId().equals(clienteId))
                .orElseThrow(() -> new ResourceNotFoundException("Cartão não encontrado para este cliente."));
        return toCartaoAplicado(cartao.getId(), cartao.getBandeira(), cartao.getNumero(), alocacao.valor());
    }

    private CartaoAplicado toCartaoAplicado(UUID cartaoId, String bandeira, String numero, BigDecimal valor) {
        String ultimosDigitos = numero.length() >= 4 ? numero.substring(numero.length() - 4) : numero;
        return new CartaoAplicado(cartaoId, bandeira, ultimosDigitos, valor.setScale(2, RoundingMode.HALF_UP));
    }

    /* RN0034, RN0035 */
    private void validarAlocacoesCartao(List<CardAllocationRequest> alocacoes, BigDecimal restante, boolean usouCupons) {
        if (restante.compareTo(BigDecimal.ZERO) <= 0) {
            if (!alocacoes.isEmpty()) {
                throw new BusinessException("Não é necessário informar cartão para esta compra: os cupons cobrem o valor total.");
            }
            return;
        }

        if (alocacoes.isEmpty()) {
            throw new BusinessException("Selecione ao menos um cartão para pagar o valor restante.");
        }

        BigDecimal soma = alocacoes.stream().map(CardAllocationRequest::valor).reduce(BigDecimal.ZERO, BigDecimal::add);

        if (soma.subtract(restante).abs().compareTo(EPSILON) > 0) {
            throw new BusinessException(
                    "A soma dos valores nos cartões (R$ " + soma + ") precisa ser igual ao valor restante da compra (R$ " + restante + ")."
            );
        }

        List<CardAllocationRequest> abaixoDoMinimo = alocacoes.stream()
                .filter(a -> a.valor().compareTo(VALOR_MINIMO_POR_CARTAO) < 0)
                .toList();

        if (abaixoDoMinimo.isEmpty()) {
            return;
        }

        /* RN0035 - só é permitido pagar menos que o mínimo quando o restante
           após os cupons já é menor que o mínimo e há um único cartão envolvido */
        boolean excecaoPermitida = usouCupons && alocacoes.size() == 1 && restante.compareTo(VALOR_MINIMO_POR_CARTAO) < 0;

        if (!excecaoPermitida) {
            throw new BusinessException(
                    "Cada cartão precisa receber ao menos R$ " + VALOR_MINIMO_POR_CARTAO
                            + ",00. Valores menores só são permitidos quando o restante após os cupons for inferior a esse mínimo."
            );
        }
    }

    private String gerarNumero() {
        return CodigoSequencial.proximo("PED", orderRepository.findMaxNumero());
    }

    private EnderecoSnapshot toSnapshot(Address endereco) {
        return new EnderecoSnapshot(
                endereco.getNomeEndereco(),
                endereco.getTipoResidencia(),
                endereco.getTipoLogradouro(),
                endereco.getLogradouro(),
                endereco.getNumero(),
                endereco.getBairro(),
                endereco.getCep(),
                endereco.getCidade(),
                endereco.getEstado(),
                endereco.getPais(),
                endereco.getObservacoes()
        );
    }

    private Order buscarOrderDoCliente(UUID clienteId, UUID pedidoId) {
        return orderRepository.findById(pedidoId)
                .filter(o -> o.getCustomer().getId().equals(clienteId))
                .orElseThrow(() -> new ResourceNotFoundException("Pedido não encontrado para este cliente."));
    }

    private Customer buscarCustomer(UUID clienteId) {
        return customerRepository.findById(clienteId)
                .orElseThrow(() -> new ResourceNotFoundException("Cliente não encontrado."));
    }

    private OrderResponse toResponse(Order order) {
        List<OrderItemResponse> itens = order.getItens().stream()
                .map(i -> new OrderItemResponse(i.getProductId(), i.getNome(), i.getMarca(), List.copyOf(i.getCategorias()), i.getPrecoUnitario(), i.getQuantidade()))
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

        var cupomTroca = order.getCupomTrocaGeradoId() == null ? null
                : cupomRepository.findById(order.getCupomTrocaGeradoId()).map(cupomService::toResponse).orElse(null);

        return new OrderResponse(
                order.getId(), order.getNumero(), itens, endereco,
                order.getSubtotal(), order.getFrete(), order.getTotal(),
                cupons, cartoes, cupomTroca,
                order.getStatus(), order.getDataCriacao(),
                order.getHistorico().stream()
                        .map(h -> new HistoricoStatusResponse(h.getStatus(), h.getData(), h.getResponsavel()))
                        .toList()
        );
    }
}
