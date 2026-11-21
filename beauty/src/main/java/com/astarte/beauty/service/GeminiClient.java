package com.astarte.beauty.service;

import com.astarte.beauty.exception.BusinessException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Map;

/* RNF0044-IA item 1 - integração com a IA generativa Google Gemini (API REST
   generateContent). Escolha do grupo: o Gemini tem plano gratuito, bom
   desempenho em português e resposta em JSON com esquema definido, o que deixa
   o backend validar os produtos sugeridos antes de mostrar ao cliente.

   A chave vem da variável de ambiente GEMINI_API_KEY (nunca versionada). Se o
   modelo principal estiver sobrecarregado ou fora do ar, tenta o de reserva. */
@Slf4j
@Component
public class GeminiClient {

    private static final String URL = "https://generativelanguage.googleapis.com/v1beta/models/%s:generateContent";

    private final String chave;
    private final List<String> modelos;
    private final Duration tempoLimite;
    private final ObjectMapper mapper = new ObjectMapper();
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();

    public GeminiClient(@Value("${astarte.gemini.api-key:}") String chave,
                        @Value("${astarte.gemini.modelo:gemini-3.5-flash-lite}") String modelo,
                        @Value("${astarte.gemini.modelo-reserva:gemini-3.1-flash-lite}") String modeloReserva,
                        @Value("${astarte.gemini.tempo-limite-segundos:25}") int tempoLimite) {
        this.chave = chave == null ? "" : chave.trim();
        this.modelos = List.of(modelo, modeloReserva);
        this.tempoLimite = Duration.ofSeconds(tempoLimite);
    }

    public record Resposta(JsonNode json, String modelo) {
    }

    public boolean configurado() {
        return !chave.isBlank();
    }

    /* envia a conversa e devolve o JSON gerado pela IA, no formato do esquema */
    public Resposta gerarJson(String instrucoes, List<Map<String, Object>> conversa, Map<String, Object> esquema) {
        if (!configurado()) {
            throw new BusinessException("O assistente não está disponível: a chave da IA generativa (GEMINI_API_KEY) "
                    + "não foi configurada no servidor.");
        }
        Map<String, Object> corpo = Map.of(
                "systemInstruction", Map.of("parts", List.of(Map.of("text", instrucoes))),
                "contents", conversa,
                "generationConfig", Map.of(
                        "temperature", 0.5,
                        "responseMimeType", "application/json",
                        "responseSchema", esquema,
                        "thinkingConfig", Map.of("thinkingLevel", "minimal")));

        String json;
        try {
            json = mapper.writeValueAsString(corpo);
        } catch (Exception e) {
            throw new IllegalStateException("Falha ao montar a requisição para a IA.", e);
        }

        for (String modelo : modelos) {
            try {
                HttpRequest requisicao = HttpRequest.newBuilder(URI.create(URL.formatted(modelo)))
                        .timeout(tempoLimite)
                        .header("Content-Type", "application/json; charset=utf-8")
                        .header("x-goog-api-key", chave)
                        .POST(HttpRequest.BodyPublishers.ofString(json, StandardCharsets.UTF_8))
                        .build();
                HttpResponse<String> resposta = http.send(requisicao, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
                if (resposta.statusCode() == 200) {
                    JsonNode raiz = mapper.readTree(resposta.body());
                    String texto = raiz.path("candidates").path(0).path("content").path("parts").path(0).path("text").asText("");
                    if (!texto.isBlank()) {
                        return new Resposta(mapper.readTree(texto), modelo);
                    }
                    log.warn("Gemini {} respondeu sem conteúdo: {}", modelo, resposta.body());
                } else {
                    log.warn("Gemini {} respondeu HTTP {}: {}", modelo, resposta.statusCode(), resposta.body());
                    if (resposta.statusCode() == 400 || resposta.statusCode() == 403) {
                        break; // chave inválida ou requisição recusada: o reserva também recusaria
                    }
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            } catch (Exception e) {
                log.warn("Falha ao chamar o Gemini {}: {}", modelo, e.getMessage());
            }
        }
        throw new BusinessException("O assistente está indisponível no momento. Tente novamente em instantes.");
    }
}
