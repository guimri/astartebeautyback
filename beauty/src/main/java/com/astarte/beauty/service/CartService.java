package com.astarte.beauty.service;

import com.astarte.beauty.dto.cart.CartItemRequest;
import com.astarte.beauty.dto.cart.CartItemResponse;
import com.astarte.beauty.dto.cart.CartResponse;
import com.astarte.beauty.exception.BusinessException;
import com.astarte.beauty.exception.ResourceNotFoundException;
import com.astarte.beauty.model.CartItem;
import com.astarte.beauty.model.Customer;
import com.astarte.beauty.model.Product;
import com.astarte.beauty.repository.CartItemRepository;
import com.astarte.beauty.repository.CustomerRepository;
import com.astarte.beauty.repository.ProductRepository;
import com.astarte.beauty.model.enums.OperacaoLog;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/* RF0031, RF0032, RN0031. O estoque "disponível" de um produto é
   estoque - reservado; cada item no carrinho de qualquer cliente soma em
   reservado, e esse valor só é liberado quando o item sai do carrinho
   (removido, zerado ou substituído por uma quantidade menor). */
@Service
@RequiredArgsConstructor
public class CartService {

    private final CartItemRepository cartItemRepository;
    private final ProductRepository productRepository;
    private final CustomerRepository customerRepository;
    private final LogService logService;

    @Transactional(readOnly = true)
    public CartResponse listar(UUID clienteId) {
        buscarCustomer(clienteId);
        return toResponse(cartItemRepository.findByCustomerId(clienteId));
    }

    /* RF0031, RN0031 - não permite adicionar item indisponível nem acima do estoque */
    @Transactional
    public CartResponse adicionar(UUID clienteId, CartItemRequest request) {
        Customer customer = buscarCustomer(clienteId);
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

        product.setReservado(product.getReservado() + request.quantidade());
        productRepository.save(product);

        logService.registrar("CartItem", OperacaoLog.INSERCAO, "Inclusão de item no carrinho do cliente " + clienteId,
                Map.of("productId", product.getId(), "quantidadeAdicionada", request.quantidade(), "quantidadeNoCarrinho", item.getQuantidade()));

        return toResponse(cartItemRepository.findByCustomerId(clienteId));
    }

    /* RF0032 - editar a quantidade de um item já no carrinho. Quantidade 0 remove o item. */
    @Transactional
    public CartResponse alterarQuantidade(UUID clienteId, UUID productId, int novaQuantidade) {
        buscarCustomer(clienteId);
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

        return toResponse(cartItemRepository.findByCustomerId(clienteId));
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

        return toResponse(cartItemRepository.findByCustomerId(clienteId));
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

    private CartResponse toResponse(List<CartItem> itens) {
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

        return new CartResponse(respostas, subtotal, quantidadeItens, pesoTotalGramas);
    }
}
