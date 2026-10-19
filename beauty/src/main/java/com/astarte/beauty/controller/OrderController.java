package com.astarte.beauty.controller;

import com.astarte.beauty.dto.order.CheckoutRequest;
import com.astarte.beauty.dto.order.OrderResponse;
import com.astarte.beauty.service.CartService;
import com.astarte.beauty.service.OrderService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/clientes/{clienteId}/pedidos")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;
    private final CartService cartService;

    @GetMapping
    public ResponseEntity<List<OrderResponse>> listar(@PathVariable UUID clienteId) {
        return ResponseEntity.ok(orderService.listar(clienteId));
    }

    @GetMapping("/{pedidoId}")
    public ResponseEntity<OrderResponse> buscarPorId(@PathVariable UUID clienteId, @PathVariable UUID pedidoId) {
        return ResponseEntity.ok(orderService.buscarPorId(clienteId, pedidoId));
    }

    /* RF0033, RF0038 */
    @PostMapping
    public ResponseEntity<OrderResponse> finalizar(
            @PathVariable UUID clienteId,
            @Valid @RequestBody CheckoutRequest request
    ) {
        cartService.prepararCompra(clienteId); // RN0032, RN0044, RNF0042 - em transação própria
        return ResponseEntity.status(HttpStatus.CREATED).body(orderService.finalizar(clienteId, request));
    }
}
