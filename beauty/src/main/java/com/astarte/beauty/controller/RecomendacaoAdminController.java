package com.astarte.beauty.controller;

import com.astarte.beauty.dto.recomendacao.FeedbackResponse;
import com.astarte.beauty.dto.recomendacao.ModeloResponse;
import com.astarte.beauty.dto.recomendacao.RankingClienteResponse;
import com.astarte.beauty.service.ChatbotService;
import com.astarte.beauty.service.RecomendacaoService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/* RNF0044-IA item 3 - acompanhamento do treinamento pela administração:
   versões do modelo (dados usados e resultado), feedback registrado no chat,
   recomendações que o modelo atual gera para cada cliente e treino manual. */
@RestController
@RequestMapping("/api/admin/recomendacao")
@RequiredArgsConstructor
public class RecomendacaoAdminController {

    private final RecomendacaoService recomendacaoService;
    private final ChatbotService chatbotService;

    @GetMapping("/modelos")
    public ResponseEntity<List<ModeloResponse>> modelos() {
        return ResponseEntity.ok(recomendacaoService.historico());
    }

    @PostMapping("/modelos/treinar")
    public ResponseEntity<ModeloResponse> treinar() {
        return ResponseEntity.ok(recomendacaoService.treinar("MANUAL"));
    }

    @GetMapping("/avaliacoes")
    public ResponseEntity<List<FeedbackResponse>> avaliacoes() {
        return ResponseEntity.ok(chatbotService.avaliacoesRecentes());
    }

    @GetMapping("/clientes")
    public ResponseEntity<List<RankingClienteResponse>> rankings() {
        return ResponseEntity.ok(recomendacaoService.rankingsDosClientes());
    }
}
