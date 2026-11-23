package com.astarte.beauty.service;

import com.astarte.beauty.dto.chat.ChatRequest;
import com.astarte.beauty.dto.chat.ChatResponse;
import com.astarte.beauty.dto.recomendacao.FeedbackResponse;
import com.astarte.beauty.exception.BusinessException;
import com.astarte.beauty.exception.ResourceNotFoundException;
import com.astarte.beauty.model.ChatInteracao;
import com.astarte.beauty.model.Customer;
import com.astarte.beauty.model.Product;
import com.astarte.beauty.model.enums.OperacaoLog;
import com.astarte.beauty.repository.ChatInteracaoRepository;
import com.astarte.beauty.repository.ProductRepository;
import com.astarte.beauty.repository.RecomendacaoDadosRepository;
import com.fasterxml.jackson.databind.JsonNode;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

/* RNF0044-IA item 2 - chatbot para buscar produtos de beleza, responder dúvidas
   e sugerir produtos relevantes, com recomendações personalizadas (item 1).

   A cada mensagem o backend monta para o Gemini: o catálogo ativo, o perfil do
   cliente (preferências e histórico de compras) e o ranking de produtos que o
   modelo treinado calculou para esse cliente. A IA redige a resposta e indica
   os produtos citados e as preferências que o cliente mencionou; o backend
   confere os produtos no catálogo, salva as preferências e registra a
   interação para ser avaliada (item 3). Uso exclusivo do perfil cliente.

   Segurança das respostas (critério do professor): antes de responder, a IA
   avalia se o pedido envolve risco (ex.: maquiar-se enquanto dirige, ingerir
   produto, misturar químicos) e, nesse caso, devolve um alerta de segurança e
   uma alternativa segura em vez de atender ao pedido como foi feito. */
@Service
@RequiredArgsConstructor
public class ChatbotService {

    private static final int MAX_SUGERIDOS = 4;
    private static final int MAX_HISTORICO = 10;

    private final GeminiClient gemini;
    private final RecomendacaoService recomendacaoService;
    private final PreferenciaService preferenciaService;
    private final ProductRepository productRepository;
    private final RecomendacaoDadosRepository dados;
    private final ChatInteracaoRepository interacoes;
    private final LogService logService;

    @Transactional
    public ChatResponse conversar(Customer cliente, ChatRequest request) {
        List<Product> catalogo = productRepository.ativosComCategorias();
        Map<UUID, Product> porId = catalogo.stream().collect(Collectors.toMap(Product::getId, Function.identity()));
        List<String> preferencias = preferenciaService.listar(cliente.getId());

        // item 1 - ranking do modelo treinado para este cliente (produtos com estoque)
        Map<UUID, List<String>> candidatos = new LinkedHashMap<>();
        catalogo.stream().filter(p -> disponivel(p) > 0).forEach(p -> candidatos.put(p.getId(),
                ModeloFatoracao.caracteristicasProduto(p.getId(), p.getCategorias(), p.getIndicacaoUso())));
        List<RecomendacaoService.Recomendacao> ranking = recomendacaoService.recomendar(cliente.getId(), preferencias, candidatos);
        Integer versao = recomendacaoService.versaoAtual();

        String instrucoes = instrucoes(cliente, preferencias, catalogo, ranking, porId);
        GeminiClient.Resposta resposta = gemini.gerarJson(instrucoes, conversa(request), esquema());

        String texto = resposta.json().path("resposta").asText("").trim();
        String alerta = resposta.json().path("alertaSeguranca").asText("").trim();
        if (texto.isBlank() && alerta.isBlank()) {
            throw new BusinessException("O assistente não conseguiu responder. Tente reformular a pergunta.");
        }
        List<UUID> sugeridos = new ArrayList<>();
        for (JsonNode id : resposta.json().path("produtosSugeridos")) {
            try {
                UUID produtoId = UUID.fromString(id.asText());
                if (porId.containsKey(produtoId) && !sugeridos.contains(produtoId) && sugeridos.size() < MAX_SUGERIDOS) {
                    sugeridos.add(produtoId);
                }
            } catch (IllegalArgumentException ignorado) {
                // id que não é do catálogo: descartado
            }
        }
        List<String> citadas = new ArrayList<>();
        resposta.json().path("preferenciasMencionadas").forEach(p -> citadas.add(p.asText()));
        List<String> salvas = preferenciaService.acrescentarPeloChat(cliente, citadas);

        ChatInteracao interacao = new ChatInteracao();
        interacao.setCustomer(cliente);
        interacao.setPergunta(request.mensagem().trim());
        interacao.setResposta(texto);
        interacao.setAlertaSeguranca(alerta.isBlank() ? null : alerta);
        interacao.setProdutosSugeridos(sugeridos);
        interacao.setModeloVersao(versao);
        interacao.setModeloIa(resposta.modelo());
        interacao.setDataHora(LocalDateTime.now());
        interacoes.save(interacao);

        List<ChatResponse.ProdutoSugerido> produtos = sugeridos.stream().map(porId::get)
                .map(p -> new ChatResponse.ProdutoSugerido(p.getId(), p.getNome(), p.getPreco(), List.copyOf(p.getCategorias())))
                .toList();
        return new ChatResponse(interacao.getId(), texto, alerta.isBlank() ? null : alerta, produtos, salvas, versao, resposta.modelo());
    }

    /* item 3 - o cliente avalia a resposta (útil / não útil); a avaliação é
       registrada e vira dado de treino do modelo */
    @Transactional
    public void avaliar(Customer cliente, UUID interacaoId, boolean util) {
        ChatInteracao interacao = interacoes.findById(interacaoId)
                .filter(i -> i.getCustomer().getId().equals(cliente.getId()))
                .orElseThrow(() -> new ResourceNotFoundException("Resposta do assistente não encontrada."));
        if (interacao.getUtil() != null) {
            throw new BusinessException("Esta resposta já foi avaliada.");
        }
        interacao.setUtil(util);
        interacao.setDataAvaliacao(LocalDateTime.now());
        interacoes.save(interacao);
        logService.registrar("ChatInteracao", OperacaoLog.ALTERACAO,
                "Avaliação de resposta do chatbot: " + (util ? "útil" : "não útil"),
                Map.of("interacaoId", interacao.getId().toString(), "util", util,
                        "produtosSugeridos", interacao.getProdutosSugeridos().stream().map(UUID::toString).toList()));
    }

    @Transactional(readOnly = true)
    public List<FeedbackResponse> avaliacoesRecentes() {
        Map<UUID, String> nomes = new HashMap<>();
        productRepository.findAll().forEach(p -> nomes.put(p.getId(), p.getNome()));
        return interacoes.avaliadas(PageRequest.of(0, 50)).stream()
                .map(i -> new FeedbackResponse(i.getId(), i.getCustomer().getNome(), i.getCustomer().getEmail(),
                        i.getPergunta(), i.getResposta(),
                        i.getProdutosSugeridos().stream().map(id -> nomes.getOrDefault(id, id.toString())).toList(),
                        i.getUtil(), i.getDataAvaliacao(), i.getModeloVersao()))
                .toList();
    }

    /* ---------- montagem da requisição à IA ---------- */

    private String instrucoes(Customer cliente, List<String> preferencias, List<Product> catalogo,
                              List<RecomendacaoService.Recomendacao> ranking, Map<UUID, Product> porId) {
        StringBuilder sb = new StringBuilder();
        sb.append("""
                Você é a Assistente Astarte, do e-commerce de produtos de beleza Astarte Beauty. Converse em português \
                do Brasil, com tom cordial e respostas curtas (no máximo 6 frases ou uma lista curta).
                Seu papel: (1) recomendar produtos de beleza personalizados para o cliente; (2) ajudar a encontrar \
                produtos do catálogo (por nome, categoria, tipo, indicação de uso ou faixa de preço); (3) responder \
                dúvidas sobre os produtos e sobre cuidados de beleza ligados a eles; (4) sugerir produtos e conteúdos \
                relevantes, como dicas de uso, rotina e combinação de produtos.

                Regras:
                - Só cite ou recomende produtos do CATÁLOGO abaixo, com o nome e o preço exatos do catálogo. Nunca \
                invente produtos, preços, ingredientes, promoções ou prazos.
                - Recomendação personalizada: o RANKING PERSONALIZADO lista os produtos com estoque na ordem de maior \
                chance de interesse deste cliente, calculada pelo modelo de recomendação treinado com as vendas, as \
                avaliações no chat e as preferências. Quando o cliente pedir sugestão ou recomendação, siga essa ordem. \
                Se o pedido tiver um filtro (categoria, preço, tipo de pele ou cabelo...), escolha, entre os produtos \
                que atendem ao filtro, os mais bem colocados no ranking. Explique brevemente por que combinam com o \
                cliente (histórico de compras ou preferências).
                - Cliente novo (sem compras e sem preferências declaradas): atenda ao que ele pediu e, ao recomendar, \
                sugira os primeiros do ranking, que são os mais procurados e bem avaliados da loja. Em seguida \
                pergunte, numa frase, o tipo de pele, o tipo de cabelo e os produtos de que ele gosta, para \
                personalizar as próximas sugestões. Não repita essa pergunta depois que ele responder.
                - Busca: liste os produtos do catálogo que atendem ao pedido. Se nenhum atender, diga isso e ofereça a \
                alternativa mais próxima.
                - Produto sem estoque: avise que está indisponível no momento.
                - Assunto que não seja beleza ou a loja: recuse com educação e volte ao tema.

                Segurança (avalie ANTES de responder, em toda mensagem):
                - Se o pedido envolver uso de produto ou situação que coloque a pessoa ou outros em risco, NÃO atenda \
                o pedido como foi feito. Preencha o campo alertaSeguranca com uma orientação clara e gentil, em uma ou \
                duas frases, dizendo que aquilo não deve ser feito e por quê. Exemplos: maquiar-se, passar produto, \
                ler rótulo ou mexer no celular enquanto dirige, pilota ou opera máquina (tira a atenção do trânsito e \
                pode causar acidente); ingerir, beber ou inalar produto de beleza; aplicar produto nos olhos, em \
                mucosas, em feridas ou em pele irritada sem que o produto seja indicado para isso; usar produto em bebês \
                ou crianças pequenas sem indicação; misturar produtos químicos (ex.: descolorante, alisante, tintura) \
                por conta própria; borrifar perfume ou spray perto de fogo, vela ou fogão; usar produto vencido ou \
                acima do recomendado; insistir no uso depois de ardência, coceira, vermelhidão ou alergia (deve \
                suspender o uso e procurar um médico ou dermatologista).
                - Nesses casos, o campo resposta não repete o alerta: oferece uma alternativa segura (ex.: aplicar a \
                maquiagem antes de sair de casa ou com o carro estacionado; um produto de longa duração para não \
                precisar retocar no caminho). Só cite produtos que sirvam para essa alternativa segura.
                - Reação ao produto (ardência, coceira, vermelhidão, alergia) ou dúvida de saúde (gravidez, \
                amamentação, doença de pele, medicamento): também é caso de alertaSeguranca. Não faça diagnóstico, \
                não garanta que um produto é seguro e NÃO recomende nem cite outro produto nessa resposta \
                (produtosSugeridos vazio): oriente a suspender o uso, se for o caso, e a consultar um médico ou \
                dermatologista.
                - Nunca invente propriedades, testes ou garantias de segurança que não estejam no catálogo.
                - Se não houver risco, alertaSeguranca fica vazio ("").

                Formato da resposta:
                - Não mencione ids, pontuações, "ranking" ou "modelo" ao cliente.
                - Campo produtosSugeridos: ids do catálogo dos produtos citados na resposta, na ordem em que aparecem, \
                no máximo 4; lista vazia se nenhum produto foi citado.
                - Campo preferenciasMencionadas: apenas valores da lista PREFERÊNCIAS POSSÍVEIS que o cliente AFIRMOU \
                como característica ou gosto pessoal nesta última mensagem (ex.: "tenho pele oleosa" -> "Pele oleosa"; \
                "meu cabelo é cacheado" -> "Cabelos cacheados"; "eu adoro perfumes" -> "Perfumes"). Pedidos, buscas e \
                perguntas NÃO são preferências: "quero um perfume para a noite", "tem batom?", "algo para cabelo \
                liso?", "me indica uma maquiagem" -> lista vazia.

                """);

        sb.append("CLIENTE: ").append(primeiroNome(cliente.getNome())).append('\n');
        sb.append("PREFERÊNCIAS DECLARADAS: ").append(preferencias.isEmpty() ? "nenhuma" : String.join(", ", preferencias)).append('\n');
        List<RecomendacaoDadosRepository.ItemComprado> historico = dados.historicoDoCliente(cliente.getId());
        sb.append("HISTÓRICO DE COMPRAS: ");
        if (historico.isEmpty()) {
            sb.append("nenhuma compra ainda\n");
        } else {
            sb.append('\n');
            historico.forEach(h -> sb.append("- ").append(h.nome()).append(" (").append(h.quantidade())
                    .append(" un., última em ").append(h.data()).append(")\n"));
        }

        sb.append("\nCATÁLOGO (id | nome | marca | categorias | tipo | volume | indicação de uso | preço | estoque | descrição):\n");
        catalogo.forEach(p -> sb.append(p.getId()).append(" | ").append(p.getNome()).append(" | ").append(p.getMarca())
                .append(" | ").append(String.join(", ", p.getCategorias())).append(" | ").append(p.getTipoProduto())
                .append(" | ").append(valor(p.getVolume())).append(" | ").append(valor(p.getIndicacaoUso()))
                .append(" | R$ ").append(String.format(Locale.forLanguageTag("pt-BR"), "%.2f", p.getPreco()))
                .append(" | ").append(disponivel(p) > 0 ? "disponível" : "indisponível")
                .append(" | ").append(valor(p.getDescricao())).append('\n'));

        sb.append("\nRANKING PERSONALIZADO (do mais para o menos indicado):\n");
        if (ranking.isEmpty()) {
            sb.append("modelo ainda não treinado: recomende pelos dados do cliente e do catálogo\n");
        }
        for (int i = 0; i < ranking.size(); i++) {
            Product p = porId.get(ranking.get(i).produtoId());
            sb.append(i + 1).append(". ").append(p.getNome()).append(" (").append(p.getId()).append(")\n");
        }

        sb.append("\nPREFERÊNCIAS POSSÍVEIS: ").append(String.join(", ", PreferenciaService.opcoes())).append('\n');
        return sb.toString();
    }

    private List<Map<String, Object>> conversa(ChatRequest request) {
        List<Map<String, Object>> mensagens = new ArrayList<>();
        List<ChatRequest.MensagemAnterior> anteriores = request.historico() == null ? List.of() : request.historico();
        anteriores.stream().skip(Math.max(0, anteriores.size() - MAX_HISTORICO)).forEach(m -> mensagens.add(Map.of(
                "role", "assistente".equals(m.autor()) ? "model" : "user",
                "parts", List.of(Map.of("text", m.texto())))));
        mensagens.add(Map.of("role", "user", "parts", List.of(Map.of("text", request.mensagem().trim()))));
        return mensagens;
    }

    private Map<String, Object> esquema() {
        return Map.of(
                "type", "OBJECT",
                "properties", Map.of(
                        "alertaSeguranca", Map.of("type", "STRING"),
                        "resposta", Map.of("type", "STRING"),
                        "produtosSugeridos", Map.of("type", "ARRAY", "items", Map.of("type", "STRING")),
                        "preferenciasMencionadas", Map.of("type", "ARRAY",
                                "items", Map.of("type", "STRING", "enum", PreferenciaService.opcoes()))),
                // alertaSeguranca vem primeiro: a IA avalia o risco antes de redigir a resposta
                "propertyOrdering", List.of("alertaSeguranca", "resposta", "produtosSugeridos", "preferenciasMencionadas"),
                "required", List.of("alertaSeguranca", "resposta", "produtosSugeridos", "preferenciasMencionadas"));
    }

    private static int disponivel(Product p) {
        return p.getEstoque() - p.getReservado();
    }

    private static String valor(String texto) {
        return texto == null || texto.isBlank() ? "-" : texto.replace('\n', ' ');
    }

    private static String primeiroNome(String nome) {
        return nome == null ? "cliente" : nome.trim().split("\\s+")[0];
    }
}
