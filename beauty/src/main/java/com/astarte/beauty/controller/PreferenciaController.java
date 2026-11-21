package com.astarte.beauty.controller;

import com.astarte.beauty.dto.chat.PreferenciasDTO;
import com.astarte.beauty.service.PreferenciaService;
import com.astarte.beauty.service.RecomendacaoService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

/* RNF0044-IA - preferências do cliente (aba Preferências da Minha Conta) */
@RestController
@RequestMapping("/api/clientes/{clienteId}/preferencias")
@RequiredArgsConstructor
public class PreferenciaController {

    private final PreferenciaService preferenciaService;
    private final RecomendacaoService recomendacaoService;

    @GetMapping
    public ResponseEntity<PreferenciasDTO> consultar(@PathVariable UUID clienteId) {
        return ResponseEntity.ok(preferenciaService.consultar(clienteId));
    }

    @PutMapping
    public ResponseEntity<PreferenciasDTO> alterar(@PathVariable UUID clienteId, @Valid @RequestBody PreferenciasDTO request) {
        PreferenciasDTO resposta = preferenciaService.alterar(clienteId, request.preferencias());
        recomendacaoService.treinarEmSegundoPlano("PREFERENCIAS");
        return ResponseEntity.ok(resposta);
    }
}
