package com.astarte.beauty.controller;

import com.astarte.beauty.dto.order.OrderResponse;
import com.astarte.beauty.model.enums.OrderStatus;
import com.astarte.beauty.service.PedidoAdminService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

/* Restrito a ADMINISTRADOR/GERENTE pelo SecurityConfig (/api/admin/**) */
@RestController
@RequestMapping("/api/admin/pedidos")
@RequiredArgsConstructor
public class AdminOrderController {

    private final PedidoAdminService service;

    @GetMapping
    public ResponseEntity<List<OrderResponse>> listar(@RequestParam(required = false) OrderStatus status) {
        return ResponseEntity.ok(service.listar(status));
    }

    /* RF0039 */
    @PatchMapping("/{pedidoId}/despacho")
    public ResponseEntity<OrderResponse> despachar(@PathVariable UUID pedidoId) {
        return ResponseEntity.ok(service.despachar(pedidoId));
    }

    /* RF0040 */
    @PatchMapping("/{pedidoId}/entrega")
    public ResponseEntity<OrderResponse> confirmarEntrega(@PathVariable UUID pedidoId) {
        return ResponseEntity.ok(service.confirmarEntrega(pedidoId));
    }
}
