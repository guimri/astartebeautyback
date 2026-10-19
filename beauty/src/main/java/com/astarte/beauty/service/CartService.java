package com.astarte.beauty.service;

import com.astarte.beauty.dto.cart.CartItemRequest;
import com.astarte.beauty.dto.cart.CartItemResponse;
import com.astarte.beauty.dto.cart.CartResponse;
import com.astarte.beauty.dto.cart.RemovedCartItemResponse;
import com.astarte.beauty.exception.BusinessException;
import com.astarte.beauty.exception.ResourceNotFoundException;
import com.astarte.beauty.model.CartItem;
import com.astarte.beauty.model.Customer;
import com.astarte.beauty.model.Product;
import com.astarte.beauty.model.RemovedCartItem;
import com.astarte.beauty.model.SystemParams;
import com.astarte.beauty.model.enums.MotivoRemocao;
import com.astarte.beauty.model.enums.OperacaoLog;
import com.astarte.beauty.repository.CartItemRepository;
import com.astarte.beauty.repository.CustomerRepository;
import com.astarte.beauty.repository.ProductRepository;
import com.astarte.beauty.repository.RemovedCartItemRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/* RF0031, RF0032, RN0031. O estoque "disponível" de um produto é
   estoque - reservado; cada item no carrinho de qualquer cliente soma em
   reservado (RN0044 - bloqueio temporário), e esse valor só é liberado
   quando o item sai do carrinho (removido, expirado ou com quantidade menor)
   ou quando a compra é aprovada ou reprovada (RF0053 / RN0028).

   RN0044 / RN0045 - o bloqueio dura o prazo parametrizado, contado a partir
   do último item incluído; o cliente é avisado antes do fim e, ao expirar,
   todos os itens saem do carrinho e são desbloqueados.
   RNF0042 - itens retirados por expiração continuam listados e a compra fica
   bloqueada até serem adicionados novamente (ou dispensados).
   RN0032 - se o estoque mudou desde a adição, a quantidade é ajustada ou o
   item removido, com notificação ao cliente. */
@Service
@RequiredArgsConstructor
public class CartService {

    private final CartItemRepository cartItemRepository;
    private final RemovedCartItemRepository removedCartItemRepository;
    private final ProductRepository productRepository;
    private final CustomerRepository customerRepository;
    private final SystemParamsService systemParamsService;
    private final NotificationService notificationService;
    private final LogService logService;

    /* consulta do carrinho pelo cliente: aplica expiração, aviso e revalidação de estoque */
    @Transactional
    public CartResponse listar(UUID clienteId, boolean revalidar) {
        Customer customer = buscarCustomer(clienteId);
        processarExpiracao(customer);
        List<String> avisos = revalidar ? revalidarEstoque(customer) : List.of();
        return toResponse(clienteId, avisos);
    }

    /* visão do carrinho sem efeitos colaterais (frete e finalização da compra) */
    @Transactional(readOnly = true)
    public CartResponse montar(UUID clienteId) {
        buscarCustomer(clienteId);
        return toResponse(clienteId, List.of());
    }

    /* RF0031, RN0031 - não permite adicionar item indisponível nem acima do estoque */
    @Transactional
    public CartResponse adicionar(UUID clienteId, CartItemRequest request) {
        Customer customer = buscarCustomer(clienteId);
        processarExpiracao(customer);
        Product product = buscarProduct(request.productId());

        if (!product.isAtivo()) {
            throw new BusinessException("Produto indisponível no momento.");
        }

        int disponivel = product.getEstoque() - product.getReservado();
        if (disponivel <= 0) {
            throw new BusinessException("Produto sem estoque disponível no momento.");
        }
        if (request.quantidade() > disponivel) {
            throw new BusinessException("Apenas " + disponivel + " unidade(s) disponível(is) em estoque.");
        }

        CartItem item = cartItemRepository.findByCustomerIdAndProductId(clienteId, product.getId())
                .orElseGet(() -> {
                    CartItem novo = new CartItem();
                    novo.setCustomer(customer);
                    novo.setProduct(product);
                    novo.setQuantidade(0);
                    return novo;
                });

        item.setQuantidade(item.getQuantidade() + request.quantidade());
        item.setAdicionadoEm(LocalDateTime.now());
        cartItemRepository.save(item);

        /* RN0044 - o prazo passa a contar do último item incluído: o aviso volta a valer */
        cartItemRepository.findByCustomerId(clienteId).forEach(i -> i.setAvisoExpiracaoEnviado(false));

        /* RNF0042 - o item retirado foi adicionado novamente */
        removedCartItemRepository.deleteByCustomerIdAndProductId(clienteId, product.getId());

        product.setReservado(product.getReservado() + request.quantidade());
        productRepository.save(product);

        logService.registrar("CartItem", OperacaoLog.INSERCAO, "Inclusão de item no carrinho do cliente " + clienteId,
                Map.of("productId", product.getId(), "quantidadeAdicionada", request.quantidade(), "quantidadeNoCarrinho", item.getQuantidade()));

        return toResponse(clienteId, List.of());
    }

    /* RF0032 - editar a quantidade de um item já no carrinho. Quantidade 0 remove o item. */
    @Transactional
    public CartResponse alterarQuantidade(UUID clienteId, UUID productId, int novaQuantidade) {
        processarExpiracao(buscarCustomer(clienteId));
        CartItem item = buscarItemDoCarrinho(clienteId, productId);
        Product product = item.getProduct();

        if (novaQuantidade == 0) {
            return remover(clienteId, productId);
        }

        int disponivelConsiderandoItemAtual = product.getEstoque() - product.getReservado() + item.getQuantidade();
        if (novaQuantidade > disponivelConsiderandoItemAtual) {
            throw new BusinessException(
                    "Apenas " + disponivelConsiderandoItemAtual + " unidade(s) disponível(is) em estoque."
            );
        }

        int delta = novaQuantidade - item.getQuantidade();
        product.setReservado(product.getReservado() + delta);
        productRepository.save(product);

        item.setQuantidade(novaQuantidade);
        cartItemRepository.save(item);

        logService.registrar("CartItem", OperacaoLog.ALTERACAO, "Alteração de quantidade no carrinho do cliente " + clienteId,
                Map.of("productId", productId, "quantidade", novaQuantidade));

        return toResponse(clienteId, List.of());
    }

    @Transactional
    public CartResponse remover(UUID clienteId, UUID productId) {
        buscarCustomer(clienteId);
        CartItem item = buscarItemDoCarrinho(clienteId, productId);
        Product product = item.getProduct();

        product.setReservado(Math.max(0, product.getReservado() - item.getQuantidade()));
        productRepository.save(product);

        cartItemRepository.delete(item);

        logService.registrar("CartItem", OperacaoLog.ALTERACAO, "Exclusão de item do carrinho do cliente " + clienteId,
                Map.of("productId", productId, "quantidadeRemovida", item.getQuantidade()));

        return toResponse(clienteId, List.of());
    }

    /* RNF0042 - o cliente dispensa a lista de itens retirados */
    @Transactional
    public CartResponse dispensarRemovidos(UUID clienteId) {
        buscarCustomer(clienteId);
        removedCartItemRepository.deleteByCustomerId(clienteId);
        return toResponse(clienteId, List.of());
    }

    /* Executado antes da finalização da compra (RF0033): aplica expiração e
       revalidação de estoque numa transação própria e impede a compra se o
       carrinho mudou (RN0032) ou se há itens retirados por expiração (RNF0042). */
    @Transactional
    public void prepararCompra(UUID clienteId) {
        Customer customer = buscarCustomer(clienteId);
        processarExpiracao(customer);
        List<String> avisos = revalidarEstoque(customer);
        if (!avisos.isEmpty()) {
            throw new BusinessException(String.join(" ", avisos) + " Revise o carrinho antes de concluir a compra.");
        }
        boolean temExpirados = removedCartItemRepository.findByCustomerId(clienteId).stream()
                .anyMatch(r -> r.getMotivo() == MotivoRemocao.EXPIRADO);
        if (temExpirados) {
            throw new BusinessException("Há itens retirados do carrinho por expiração do prazo de bloqueio. "
                    + "Adicione-os novamente ou dispense-os para concluir a compra.");
        }
    }

    /* RN0044 / RN0045 - aviso antes do fim do bloqueio e expiração. Usado nas
       consultas do cliente e na verificação periódica de todos os carrinhos. */
    @Transactional
    public void processarExpiracao(UUID clienteId) {
        customerRepository.findById(clienteId).ifPresent(this::processarExpiracao);
    }

    private void processarExpiracao(Customer customer) {
        List<CartItem> itens = cartItemRepository.findByCustomerId(customer.getId());
        if (itens.isEmpty()) {
            return;
        }

        SystemParams params = systemParamsService.atual();
        LocalDateTime agora = LocalDateTime.now();
        LocalDateTime expiraEm = expiracao(itens, params);

        if (!agora.isBefore(expiraEm)) {
            List<Map<String, Object>> liberados = new ArrayList<>();
            for (CartItem item : itens) {
                Product product = item.getProduct();
                product.setReservado(Math.max(0, product.getReservado() - item.getQuantidade()));
                productRepository.save(product);
                removedCartItemRepository.save(new RemovedCartItem(null, customer, product, item.getQuantidade(),
                        MotivoRemocao.EXPIRADO, agora));
                liberados.add(Map.of("productId", product.getId(), "quantidade", item.getQuantidade()));
                cartItemRepository.delete(item);
            }
            notificationService.notificar(customer, "Reserva do carrinho expirada",
                    "O prazo de bloqueio dos itens do seu carrinho expirou. Eles foram desbloqueados e estão listados "
                            + "como retirados: adicione-os novamente para continuar a compra.");
            logService.registrar("CartItem", OperacaoLog.ALTERACAO,
                    "Expiração do bloqueio do carrinho do cliente " + customer.getId(), liberados);
            return;
        }

        int aviso = params.getAvisoAntesExpiracaoMinutos();
        boolean jaAvisado = itens.stream().allMatch(i -> Boolean.TRUE.equals(i.getAvisoExpiracaoEnviado()));
        if (aviso > 0 && !jaAvisado && !agora.isBefore(expiraEm.minusMinutes(aviso))) {
            notificationService.notificar(customer, "Seu carrinho expira em breve",
                    "Os itens reservados no seu carrinho serão liberados em até " + aviso
                            + " minuto(s). Finalize a compra para garanti-los.");
            itens.forEach(i -> i.setAvisoExpiracaoEnviado(true));
            cartItemRepository.saveAll(itens);
        }
    }

    /* RN0032 - ajusta a quantidade ou remove itens cujo estoque mudou desde a adição */
    private List<String> revalidarEstoque(Customer customer) {
        List<String> avisos = new ArrayList<>();
        LocalDateTime agora = LocalDateTime.now();

        for (CartItem item : cartItemRepository.findByCustomerId(customer.getId())) {
            Product product = item.getProduct();
            int disponivelParaItem = product.getEstoque() - (product.getReservado() - item.getQuantidade());

            if (!product.isAtivo() || disponivelParaItem <= 0) {
                product.setReservado(Math.max(0, product.getReservado() - item.getQuantidade()));
                productRepository.save(product);
                removedCartItemRepository.save(new RemovedCartItem(null, customer, product, item.getQuantidade(),
                        MotivoRemocao.SEM_ESTOQUE, agora));
                cartItemRepository.delete(item);
                avisos.add(product.getNome() + " ficou indisponível e foi removido do carrinho.");
            } else if (item.getQuantidade() > disponivelParaItem) {
                int excedente = item.getQuantidade() - disponivelParaItem;
                product.setReservado(Math.max(0, product.getReservado() - excedente));
                productRepository.save(product);
                removedCartItemRepository.save(new RemovedCartItem(null, customer, product, excedente,
                        MotivoRemocao.ESTOQUE_REDUZIDO, agora));
                item.setQuantidade(disponivelParaItem);
                cartItemRepository.save(item);
                avisos.add("A quantidade de " + product.getNome() + " foi ajustada para " + disponivelParaItem
                        + " unidade(s) por mudança no estoque.");
            }
        }

        avisos.forEach(a -> notificationService.notificar(customer, "Disponibilidade alterada", a));
        if (!avisos.isEmpty()) {
            logService.registrar("CartItem", OperacaoLog.ALTERACAO,
                    "Revalidação de estoque do carrinho do cliente " + customer.getId(), avisos);
        }
        return avisos;
    }

    private LocalDateTime expiracao(List<CartItem> itens, SystemParams params) {
        LocalDateTime ultimaInclusao = itens.stream().map(CartItem::getAdicionadoEm)
                .max(Comparator.naturalOrder()).orElse(LocalDateTime.now());
        return ultimaInclusao.plusMinutes(params.getPrazoBloqueioCarrinhoMinutos());
    }

    private CartItem buscarItemDoCarrinho(UUID clienteId, UUID productId) {
        return cartItemRepository.findByCustomerIdAndProductId(clienteId, productId)
                .orElseThrow(() -> new ResourceNotFoundException("Item não encontrado no carrinho."));
    }

    private Product buscarProduct(UUID productId) {
        return productRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Produto não encontrado."));
    }

    private Customer buscarCustomer(UUID clienteId) {
        return customerRepository.findById(clienteId)
                .orElseThrow(() -> new ResourceNotFoundException("Cliente não encontrado."));
    }

    private CartResponse toResponse(UUID clienteId, List<String> avisos) {
        List<CartItem> itens = cartItemRepository.findByCustomerId(clienteId);
        SystemParams params = systemParamsService.atual();

        List<CartItemResponse> respostas = itens.stream().map(item -> {
            Product product = item.getProduct();
            BigDecimal subtotalItem = product.getPreco().multiply(BigDecimal.valueOf(item.getQuantidade()));
            return new CartItemResponse(
                    product.getId(),
                    product.getNome(),
                    product.getMarca(),
                    product.getImagem(),
                    product.getPreco(),
                    item.getQuantidade(),
                    subtotalItem
            );
        }).toList();

        BigDecimal subtotal = respostas.stream()
                .map(CartItemResponse::subtotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        int quantidadeItens = itens.stream().mapToInt(CartItem::getQuantidade).sum();

        double pesoTotalGramas = itens.stream()
                .mapToDouble(item -> item.getProduct().getDimensoes().getPeso() * item.getQuantidade())
                .sum();

        List<RemovedCartItemResponse> removidos = removedCartItemRepository.findByCustomerIdOrderByDataDesc(clienteId).stream()
                .map(r -> new RemovedCartItemResponse(r.getProduct().getId(), r.getProduct().getNome(), r.getQuantidade(),
                        r.getMotivo(), r.getData()))
                .toList();

        return new CartResponse(respostas, subtotal, quantidadeItens, pesoTotalGramas,
                itens.isEmpty() ? null : expiracao(itens, params), params.getPrazoBloqueioCarrinhoMinutos(),
                removidos, avisos);
    }
}
