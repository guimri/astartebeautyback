package com.astarte.beauty.controller;

import com.astarte.beauty.dto.stock.StockEntryRequest;
import com.astarte.beauty.dto.stock.StockEntryResponse;
import com.astarte.beauty.service.StockService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/estoque")
@RequiredArgsConstructor
public class StockController {

    private final StockService stockService;

    /* RF0051 */
    @PostMapping
    public ResponseEntity<StockEntryResponse> registrarEntrada(@Valid @RequestBody StockEntryRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(stockService.registrarEntrada(request));
    }
}
