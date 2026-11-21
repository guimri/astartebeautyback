package com.astarte.beauty.controller;

import com.astarte.beauty.dto.chat.AvaliacaoRequest;
import com.astarte.beauty.dto.chat.ChatRequest;
import com.astarte.beauty.dto.chat.ChatResponse;
import com.astarte.beauty.security.AuthenticatedCustomer;
import com.astarte.beauty.service.ChatbotService;
import com.astarte.beauty.service.RecomendacaoService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

/* RNF0044-IA - chatbot do cliente. Restrito ao perfil CLIENTE pelo
   SecurityConfig (critério da atividade); o cliente vem do token JWT. */
@RestController
@RequestMapping("/api/chat")
@RequiredArgsConstructor
public class ChatController {

    private final ChatbotService chatbotService;
    private final RecomendacaoService recomendacaoService;

    /* item 2 - pergunta do cliente e resposta da IA */
    @PostMapping("/mensagens")
    public ResponseEntity<ChatResponse> conversar(@AuthenticationPrincipal AuthenticatedCustomer usuario,
                                                  @Valid @RequestBody ChatRequest request) {
        ChatResponse resposta = chatbotService.conversar(usuario.getCustomer(), request);
        if (!resposta.preferenciasSalvas().isEmpty()) {
            recomendacaoService.treinarEmSegundoPlano("PREFERENCIAS"); // preferência nova entra no modelo
        }
        return ResponseEntity.ok(resposta);
    }

    /* item 3 - avaliação útil / não útil; o modelo é retreinado com o feedback */
    @PatchMapping("/interacoes/{interacaoId}/avaliacao")
    public ResponseEntity<Void> avaliar(@AuthenticationPrincipal AuthenticatedCustomer usuario,
                                        @PathVariable UUID interacaoId,
                                        @Valid @RequestBody AvaliacaoRequest request) {
        chatbotService.avaliar(usuario.getCustomer(), interacaoId, request.util());
        recomendacaoService.treinarEmSegundoPlano("FEEDBACK");
        return ResponseEntity.noContent().build();
    }
}
