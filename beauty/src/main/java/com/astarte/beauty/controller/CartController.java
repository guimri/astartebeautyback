package com.astarte.beauty.controller;

import com.astarte.beauty.dto.cart.CartItemRequest;
import com.astarte.beauty.dto.cart.CartItemUpdateRequest;
import com.astarte.beauty.dto.cart.CartResponse;
import com.astarte.beauty.service.CartService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/clientes/{clienteId}/carrinho")
@RequiredArgsConstructor
public class CartController {

    private final CartService cartService;

    @GetMapping
    public ResponseEntity<CartResponse> listar(@PathVariable UUID clienteId) {
        return ResponseEntity.ok(cartService.listar(clienteId));
    }

    @PostMapping("/itens")
    public ResponseEntity<CartResponse> adicionar(
            @PathVariable UUID clienteId,
            @Valid @RequestBody CartItemRequest request
    ) {
        return ResponseEntity.ok(cartService.adicionar(clienteId, request));
    }

    @PutMapping("/itens/{productId}")
    public ResponseEntity<CartResponse> alterarQuantidade(
            @PathVariable UUID clienteId,
            @PathVariable UUID productId,
            @Valid @RequestBody CartItemUpdateRequest request
    ) {
        return ResponseEntity.ok(cartService.alterarQuantidade(clienteId, productId, request.quantidade()));
    }

    @DeleteMapping("/itens/{productId}")
    public ResponseEntity<CartResponse> remover(@PathVariable UUID clienteId, @PathVariable UUID productId) {
        return ResponseEntity.ok(cartService.remover(clienteId, productId));
    }
}