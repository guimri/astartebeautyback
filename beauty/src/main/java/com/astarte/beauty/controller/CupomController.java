package com.astarte.beauty.controller;

import com.astarte.beauty.dto.cupom.CupomResponse;
import com.astarte.beauty.service.CupomService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
public class CupomController {

    private final CupomService cupomService;

    @GetMapping("/api/clientes/{clienteId}/cupons")
    public ResponseEntity<List<CupomResponse>> listar(@PathVariable UUID clienteId) {
        return ResponseEntity.ok(cupomService.listarDisponiveis(clienteId));
    }
}