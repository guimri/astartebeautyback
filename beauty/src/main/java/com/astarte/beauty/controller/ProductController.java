package com.astarte.beauty.controller;

import com.astarte.beauty.dto.product.ProductRequest;
import com.astarte.beauty.dto.product.ProductResponse;
import com.astarte.beauty.service.ProductService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
public class ProductController {

    private final ProductService productService;

    /* RF0015 - consulta pública do catálogo */
    @GetMapping("/api/produtos")
    public ResponseEntity<List<ProductResponse>> buscar(
            @RequestParam(required = false) String nome,
            @RequestParam(required = false) String codigo,
            @RequestParam(required = false) String categoria,
            @RequestParam(required = false) String marca,
            @RequestParam(required = false) String tipoProduto,
            @RequestParam(required = false) String indicacaoUso,
            @RequestParam(required = false) BigDecimal precoMin,
            @RequestParam(required = false) BigDecimal precoMax,
            @RequestParam(required = false) Boolean ativo
    ) {
        return ResponseEntity.ok(productService.buscar(nome, codigo, categoria, marca, tipoProduto, indicacaoUso,
                precoMin, precoMax, ativo));
    }

    @GetMapping("/api/produtos/{id}")
    public ResponseEntity<ProductResponse> buscarPorId(@PathVariable UUID id) {
        return ResponseEntity.ok(productService.buscarPorId(id));
    }

    /* RF0011 - restrito a ADMINISTRADOR/GERENTE pelo SecurityConfig (/api/admin/**) */
    @PostMapping("/api/admin/produtos")
    public ResponseEntity<ProductResponse> cadastrar(@Valid @RequestBody ProductRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(productService.cadastrar(request));
    }
}
