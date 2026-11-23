package com.astarte.beauty.controller;

import com.astarte.beauty.dto.product.InativacaoAutomaticaResponse;
import com.astarte.beauty.dto.product.ProductAdminResponse;
import com.astarte.beauty.dto.product.ProductRequest;
import com.astarte.beauty.dto.product.ProductUpdateRequest;
import com.astarte.beauty.dto.product.StatusProdutoRequest;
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

    /* RF0015 - consulta da administração (ativos e inativos, com custo e motivo de status) */
    @GetMapping("/api/admin/produtos")
    public ResponseEntity<List<ProductAdminResponse>> buscarAdmin(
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
        return ResponseEntity.ok(productService.buscarAdmin(nome, codigo, categoria, marca, tipoProduto, indicacaoUso,
                precoMin, precoMax, ativo));
    }

    /* RF0014 + RN0014 */
    @PutMapping("/api/admin/produtos/{id}")
    public ResponseEntity<ProductAdminResponse> alterar(@PathVariable UUID id, @Valid @RequestBody ProductUpdateRequest request) {
        return ResponseEntity.ok(productService.alterar(id, request));
    }

    /* RF0012 + RN0015 */
    @PatchMapping("/api/admin/produtos/{id}/inativacao")
    public ResponseEntity<ProductAdminResponse> inativar(@PathVariable UUID id, @Valid @RequestBody StatusProdutoRequest request) {
        return ResponseEntity.ok(productService.inativar(id, request));
    }

    /* RF0016 + RN0017 */
    @PatchMapping("/api/admin/produtos/{id}/ativacao")
    public ResponseEntity<ProductAdminResponse> ativar(@PathVariable UUID id, @Valid @RequestBody StatusProdutoRequest request) {
        return ResponseEntity.ok(productService.ativar(id, request));
    }

    /* RF0013 + RN0016 */
    @PostMapping("/api/admin/produtos/inativacao-automatica")
    public ResponseEntity<InativacaoAutomaticaResponse> inativarAutomaticamente() {
        return ResponseEntity.ok(productService.inativarAutomaticamente());
    }

    /* RF0011 - restrito a ADMINISTRADOR/GERENTE pelo SecurityConfig (/api/admin/**) */
    @PostMapping("/api/admin/produtos")
    public ResponseEntity<ProductResponse> cadastrar(@Valid @RequestBody ProductRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(productService.cadastrar(request));
    }
}
