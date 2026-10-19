package com.astarte.beauty.controller;

import com.astarte.beauty.dto.exchange.ExchangeCreateRequest;
import com.astarte.beauty.dto.exchange.ExchangeDecisionRequest;
import com.astarte.beauty.dto.exchange.ExchangeReceiptRequest;
import com.astarte.beauty.dto.exchange.ExchangeResponse;
import com.astarte.beauty.model.enums.ExchangeStatus;
import com.astarte.beauty.service.ExchangeService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
public class ExchangeController {

    private final ExchangeService exchangeService;

    /* RF0041 - o cliente solicita a troca a partir das compras realizadas */
    @PostMapping("/api/clientes/{clienteId}/pedidos/{pedidoId}/trocas")
    public ResponseEntity<ExchangeResponse> solicitar(
            @PathVariable UUID clienteId,
            @PathVariable UUID pedidoId,
            @Valid @RequestBody ExchangeCreateRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(exchangeService.solicitar(clienteId, pedidoId, request));
    }

    @GetMapping("/api/clientes/{clienteId}/trocas")
    public ResponseEntity<List<ExchangeResponse>> listarDoCliente(@PathVariable UUID clienteId) {
        return ResponseEntity.ok(exchangeService.listarDoCliente(clienteId));
    }

    /* RF0043 - restrito a ADMINISTRADOR/GERENTE (/api/admin/**) */
    @GetMapping("/api/admin/trocas")
    public ResponseEntity<List<ExchangeResponse>> listar(@RequestParam(required = false) ExchangeStatus status) {
        return ResponseEntity.ok(exchangeService.listar(status));
    }

    /* RF0042 */
    @PatchMapping("/api/admin/trocas/{trocaId}/autorizacao")
    public ResponseEntity<ExchangeResponse> avaliar(
            @PathVariable UUID trocaId,
            @Valid @RequestBody ExchangeDecisionRequest request
    ) {
        return ResponseEntity.ok(exchangeService.avaliar(trocaId, request.autorizar()));
    }

    /* RF0044 / RF0045 */
    @PatchMapping("/api/admin/trocas/{trocaId}/recebimento")
    public ResponseEntity<ExchangeResponse> confirmarRecebimento(
            @PathVariable UUID trocaId,
            @Valid @RequestBody ExchangeReceiptRequest request
    ) {
        return ResponseEntity.ok(exchangeService.confirmarRecebimento(trocaId, request.retornarAoEstoque()));
    }
}
