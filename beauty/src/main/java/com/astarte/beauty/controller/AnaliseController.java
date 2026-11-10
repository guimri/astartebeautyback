package com.astarte.beauty.controller;

import com.astarte.beauty.dto.analise.AnaliseVendasResponse;
import com.astarte.beauty.service.AnaliseVendasService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

/* RF0055 a RF0057 - análise gerencial do histórico de vendas.
   Restrito ao perfil ADMINISTRADOR pelo SecurityConfig (critério da atividade). */
@RestController
@RequestMapping("/api/admin/analise")
@RequiredArgsConstructor
public class AnaliseController {

    private final AnaliseVendasService service;

    /* ex.: /api/admin/analise/vendas?inicio=2026-01-01&fim=2026-06-30&categorias=Skincare&categorias=Perfumes */
    @GetMapping("/vendas")
    public ResponseEntity<AnaliseVendasResponse> consultar(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate inicio,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fim,
            @RequestParam(required = false) List<String> categorias
    ) {
        return ResponseEntity.ok(service.consultar(inicio, fim, categorias));
    }

    @GetMapping("/categorias")
    public ResponseEntity<List<String>> categorias() {
        return ResponseEntity.ok(service.categorias());
    }
}
