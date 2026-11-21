package com.astarte.beauty.service;

import com.astarte.beauty.dto.recomendacao.ModeloResponse;
import com.astarte.beauty.dto.recomendacao.RankingClienteResponse;
import com.astarte.beauty.model.Customer;
import com.astarte.beauty.model.ModeloRecomendacao;
import com.astarte.beauty.model.Product;
import com.astarte.beauty.model.enums.OperacaoLog;
import com.astarte.beauty.repository.CustomerRepository;
import com.astarte.beauty.repository.ModeloRecomendacaoRepository;
import com.astarte.beauty.repository.ProductRepository;
import com.astarte.beauty.repository.RecomendacaoDadosRepository;
import com.astarte.beauty.repository.RecomendacaoDadosRepository.ProdutoAtivo;
import com.astarte.beauty.security.UsuarioAtual;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/* RNF0044-IA item 1 e item 3 - treinamento contínuo do modelo de recomendação.

   Dados de treino: vendas (compras com pagamento aprovado), avaliações das
   respostas do chatbot (útil / não útil) e preferências dos clientes, além
   das categorias e indicações de uso dos produtos ativos.

   Incorporação de dados novos: uma verificação periódica compara o resumo
   dos dados (assinatura) com o do último treino e retreina quando entram
   vendas, preferências ou produtos; uma avaliação no chat dispara o retreino
   na hora. O administrador também pode treinar manualmente. Cada treino gera
   uma nova versão, guardada na base com os dados usados e o resultado. */
@Slf4j
@Service
@RequiredArgsConstructor
public class RecomendacaoService {

    private final RecomendacaoDadosRepository dados;
    private final ModeloRecomendacaoRepository modelos;
    private final LogService logService;
    private final CustomerRepository customerRepository;
    private final ProductRepository productRepository;

    private final ObjectMapper mapper = new ObjectMapper();
    private final ExecutorService segundoPlano = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "treino-recomendacao");
        t.setDaemon(true);
        return t;
    });

    /* último modelo carregado em memória (versão + parâmetros) */
    private volatile ModeloCarregado atual;

    private record ModeloCarregado(int versao, ModeloFatoracao modelo) {
    }

    public record Recomendacao(UUID produtoId, double pontuacao) {
    }

    /* ---------- treinamento ---------- */

    @Scheduled(fixedDelayString = "${astarte.recomendacao.intervalo-verificacao-ms:60000}", initialDelay = 20000)
    public void verificarDadosNovos() {
        try {
            Optional<ModeloRecomendacao> ultimo = modelos.findTopByOrderByVersaoDesc();
            if (ultimo.isEmpty()) {
                treinar("INICIAL");
            } else if (!ultimo.get().getAssinatura().equals(dados.assinatura())) {
                treinar("NOVOS_DADOS");
            }
        } catch (RuntimeException e) {
            log.warn("Falha na verificação de dados novos para o modelo de recomendação", e);
        }
    }

    /* usado após uma avaliação ou alteração de preferências: retreina sem
       atrasar a resposta ao cliente */
    public void treinarEmSegundoPlano(String motivo) {
        segundoPlano.submit(() -> {
            try {
                treinar(motivo);
            } catch (RuntimeException e) {
                log.warn("Falha no treino do modelo de recomendação ({})", motivo, e);
            }
        });
    }

    public synchronized ModeloResponse treinar(String motivo) {
        long inicio = System.currentTimeMillis();
        String assinatura = dados.assinatura();

        // produtos ativos e suas características
        Map<UUID, List<String>> categorias = new LinkedHashMap<>();
        Map<UUID, String> usos = new HashMap<>();
        for (ProdutoAtivo p : dados.produtosAtivos()) {
            List<String> lista = categorias.computeIfAbsent(p.id(), k -> new ArrayList<>());
            if (p.categoria() != null) {
                lista.add(p.categoria());
            }
            usos.put(p.id(), p.indicacaoUso());
        }
        Map<UUID, List<String>> produtos = new HashMap<>();
        categorias.forEach((id, cats) -> produtos.put(id, ModeloFatoracao.caracteristicasProduto(id, cats, usos.get(id))));

        // amostras: compras e avaliações
        List<ModeloFatoracao.Amostra> amostras = new ArrayList<>();
        int itensVendidos = 0;
        int pedidos = 0;
        for (var c : dados.compras()) {
            amostras.add(new ModeloFatoracao.Amostra(c.clienteId(), c.produtoId(), 1.0, 1.0 + Math.log(c.quantidade())));
            itensVendidos += c.quantidade();
            pedidos += c.pedidos();
        }
        int uteis = 0;
        int naoUteis = 0;
        for (var a : dados.avaliacoes()) {
            if (a.uteis() > 0) {
                amostras.add(new ModeloFatoracao.Amostra(a.clienteId(), a.produtoId(), 1.0, 1.5 * a.uteis()));
            }
            if (a.naoUteis() > 0) {
                amostras.add(new ModeloFatoracao.Amostra(a.clienteId(), a.produtoId(), 0.0, 1.5 * a.naoUteis()));
            }
            uteis += a.uteis();
            naoUteis += a.naoUteis();
        }

        // clientes com dados de treino e suas preferências
        Map<UUID, Set<String>> preferencias = new HashMap<>();
        dados.preferencias().forEach(p -> preferencias.computeIfAbsent(p.clienteId(), k -> new TreeSet<>()).add(p.preferencia()));
        Map<UUID, List<String>> clientes = new HashMap<>();
        amostras.forEach(a -> clientes.computeIfAbsent(a.cliente(),
                id -> ModeloFatoracao.caracteristicasCliente(id, preferencias.getOrDefault(id, Set.of()))));
        int totalPreferencias = clientes.keySet().stream().mapToInt(id -> preferencias.getOrDefault(id, Set.of()).size()).sum();

        ModeloFatoracao.Resultado resultado = ModeloFatoracao.treinar(amostras, clientes, produtos);

        ModeloRecomendacao modelo = new ModeloRecomendacao();
        modelo.setVersao(modelos.findTopByOrderByVersaoDesc().map(m -> m.getVersao() + 1).orElse(1));
        modelo.setDataTreino(LocalDateTime.now());
        modelo.setMotivo(motivo);
        modelo.setResponsavel(UsuarioAtual.identificacao());
        modelo.setClientes(clientes.size());
        modelo.setProdutos(produtos.size());
        modelo.setPedidos(pedidos);
        modelo.setItensVendidos(itensVendidos);
        modelo.setFeedbacksUteis(uteis);
        modelo.setFeedbacksNaoUteis(naoUteis);
        modelo.setPreferencias(totalPreferencias);
        modelo.setAmostras(resultado.amostras());
        modelo.setEpocas(ModeloFatoracao.EPOCAS);
        modelo.setDimensoes(ModeloFatoracao.DIMENSOES);
        modelo.setPerdaInicial(resultado.perdaInicial());
        modelo.setPerdaFinal(resultado.perdaFinal());
        modelo.setAcuracia(resultado.acuracia());
        modelo.setDuracaoMs(System.currentTimeMillis() - inicio);
        modelo.setAssinatura(assinatura);
        modelo.setParametros(serializar(resultado));
        modelos.save(modelo);

        atual = new ModeloCarregado(modelo.getVersao(), new ModeloFatoracao(resultado.fatores(), resultado.vies()));
        logService.registrar("ModeloRecomendacao", OperacaoLog.INSERCAO,
                "Treinamento do modelo de recomendação - versão " + modelo.getVersao(),
                Map.of("motivo", motivo, "clientes", clientes.size(), "produtos", produtos.size(),
                        "itensVendidos", itensVendidos, "feedbacksUteis", uteis, "feedbacksNaoUteis", naoUteis));
        log.info("Modelo de recomendação v{} treinado ({}) em {} ms", modelo.getVersao(), motivo, modelo.getDuracaoMs());
        return ModeloResponse.de(modelo);
    }

    /* ---------- recomendação ---------- */

    /* produtos ranqueados pelo modelo treinado para o cliente, entre os candidatos */
    public List<Recomendacao> recomendar(UUID clienteId, Collection<String> preferencias,
                                         Map<UUID, List<String>> candidatos) {
        ModeloCarregado carregado = carregar();
        if (carregado == null) {
            return List.of();
        }
        List<String> carCliente = ModeloFatoracao.caracteristicasCliente(clienteId, preferencias);
        return candidatos.entrySet().stream()
                .map(e -> new Recomendacao(e.getKey(), carregado.modelo().pontuar(carCliente, e.getKey(), e.getValue())))
                .sorted(Comparator.comparingDouble(Recomendacao::pontuacao).reversed())
                .toList();
    }

    public Integer versaoAtual() {
        ModeloCarregado carregado = carregar();
        return carregado == null ? null : carregado.versao();
    }

    /* recomendações do modelo atual para cada cliente com dados de treino
       (mostra que clientes com históricos distintos recebem sugestões diferentes) */
    public List<RankingClienteResponse> rankingsDosClientes() {
        List<Product> ativos = productRepository.ativosComCategorias();
        Map<UUID, Product> porId = new HashMap<>();
        Map<UUID, List<String>> candidatos = new LinkedHashMap<>();
        for (Product p : ativos) {
            porId.put(p.getId(), p);
            if (p.getEstoque() - p.getReservado() > 0) {
                candidatos.put(p.getId(), ModeloFatoracao.caracteristicasProduto(p.getId(), p.getCategorias(), p.getIndicacaoUso()));
            }
        }
        Map<UUID, Set<String>> preferencias = new HashMap<>();
        dados.preferencias().forEach(p -> preferencias.computeIfAbsent(p.clienteId(), k -> new TreeSet<>()).add(p.preferencia()));
        Map<UUID, List<String>> comprou = new HashMap<>();
        dados.compras().forEach(c -> comprou.computeIfAbsent(c.clienteId(), k -> new ArrayList<>())
                .add(porId.get(c.produtoId()).getNome() + " (" + c.quantidade() + ")"));
        Set<UUID> clientes = new HashSet<>(comprou.keySet());
        dados.avaliacoes().forEach(a -> clientes.add(a.clienteId()));

        return customerRepository.findAllById(clientes).stream()
                .sorted(Comparator.comparing(Customer::getNome))
                .map(c -> {
                    Set<String> prefs = preferencias.getOrDefault(c.getId(), Set.of());
                    List<RankingClienteResponse.ProdutoPontuado> top = recomendar(c.getId(), prefs, candidatos).stream()
                            .limit(3)
                            .map(r -> new RankingClienteResponse.ProdutoPontuado(r.produtoId(), porId.get(r.produtoId()).getNome(),
                                    List.copyOf(porId.get(r.produtoId()).getCategorias()), r.pontuacao()))
                            .toList();
                    return new RankingClienteResponse(c.getId(), c.getNome(), c.getEmail(), List.copyOf(prefs),
                            comprou.getOrDefault(c.getId(), List.of()).stream().sorted().toList(), top);
                })
                .toList();
    }

    public List<ModeloResponse> historico() {
        return modelos.findTop20ByOrderByVersaoDesc().stream().map(ModeloResponse::de).toList();
    }

    private ModeloCarregado carregar() {
        ModeloCarregado carregado = atual;
        Optional<ModeloRecomendacao> ultimo = modelos.findTopByOrderByVersaoDesc();
        if (ultimo.isEmpty()) {
            return null;
        }
        if (carregado == null || carregado.versao() != ultimo.get().getVersao()) {
            carregado = new ModeloCarregado(ultimo.get().getVersao(), desserializar(ultimo.get().getParametros()));
            atual = carregado;
        }
        return carregado;
    }

    /* ---------- parâmetros aprendidos (JSON) ---------- */

    private String serializar(ModeloFatoracao.Resultado r) {
        try {
            return mapper.writeValueAsString(Map.of("fatores", r.fatores(), "vies", r.vies()));
        } catch (Exception e) {
            throw new IllegalStateException("Não foi possível guardar os parâmetros do modelo.", e);
        }
    }

    private ModeloFatoracao desserializar(String json) {
        try {
            Map<String, Object> bruto = mapper.readValue(json, new TypeReference<>() {
            });
            Map<String, double[]> fatores = mapper.convertValue(bruto.get("fatores"), new TypeReference<>() {
            });
            Map<String, Double> vies = mapper.convertValue(bruto.get("vies"), new TypeReference<>() {
            });
            return new ModeloFatoracao(fatores, vies);
        } catch (Exception e) {
            throw new IllegalStateException("Não foi possível ler os parâmetros do modelo.", e);
        }
    }
}
