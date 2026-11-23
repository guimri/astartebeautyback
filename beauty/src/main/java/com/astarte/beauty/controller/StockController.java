package com.astarte.beauty.controller;

import com.astarte.beauty.dto.stock.StockEntryRequest;
import com.astarte.beauty.dto.stock.StockEntryResponse;
import com.astarte.beauty.service.StockService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/estoque")
@RequiredArgsConstructor
public class StockController {

    private final StockService stockService;

    /* RF0051 - entradas registradas (compras e reentradas por troca), da mais recente
       para a mais antiga; filtra por produto quando informado */
    @GetMapping
    public ResponseEntity<java.util.List<StockEntryResponse>> listar(@RequestParam(required = false) java.util.UUID produtoId) {
        return ResponseEntity.ok(stockService.listar(produtoId));
    }

    /* RF0051 */
    @PostMapping
    public ResponseEntity<StockEntryResponse> registrarEntrada(@Valid @RequestBody StockEntryRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(stockService.registrarEntrada(request));
    }
}
