package com.astarte.beauty.service;

import java.util.*;

/* RNF0044-IA item 3 - modelo de recomendação treinado com vendas e feedback.

   Fatoração de matriz híbrida (no estilo do LightFM):
   - cada característica tem um vetor de fatores latentes aprendido no treino;
   - o cliente é representado pela média dos vetores das suas características:
     a identificação dele ("c:<id>") e cada preferência declarada ("p:<pref>");
   - o produto, pela média dos vetores de "i:<id>", das categorias ("cat:...")
     e da indicação de uso ("uso:..."), mais um viés por produto;
   - pontuação(cliente, produto) = sigmoide(viés + cliente · produto).

   Treinamento: descida de gradiente estocástica minimizando a perda
   logística ponderada sobre as amostras:
   - compra (positiva, peso 1 + ln(quantidade));
   - resposta avaliada como útil (positiva, peso 1,5 por avaliação) e como não
     útil (negativa, peso 1,5 por avaliação) para cada produto sugerido nela;
   - a cada época, 3 produtos sem interação sorteados por amostra positiva
     (negativas implícitas, peso 0,5).
   Como as preferências e as categorias também têm vetores próprios, o modelo
   recomenda até para cliente sem compras (só com preferências) e aproxima
   clientes com gostos parecidos (filtragem colaborativa).

   A semente é fixa: os mesmos dados geram sempre o mesmo modelo. */
public final class ModeloFatoracao {

    public static final int DIMENSOES = 8;
    public static final int EPOCAS = 80;
    private static final double TAXA = 0.05;
    private static final double REGULARIZACAO = 0.01;
    private static final int NEGATIVAS_POR_POSITIVA = 3;
    private static final double PESO_NEGATIVA_IMPLICITA = 0.5;
    private static final long SEMENTE = 42L;

    /* uma amostra de treino: rótulo 1 (gostou/comprou) ou 0 (não gostou) */
    public record Amostra(UUID cliente, UUID produto, double rotulo, double peso) {
    }

    public record Resultado(Map<String, double[]> fatores, Map<String, Double> vies, int amostras,
                            double perdaInicial, double perdaFinal, double acuracia) {
    }

    private final Map<String, double[]> fatores;
    private final Map<String, Double> vies;

    public ModeloFatoracao(Map<String, double[]> fatores, Map<String, Double> vies) {
        this.fatores = fatores;
        this.vies = vies;
    }

    /* ---------- características ---------- */

    public static List<String> caracteristicasCliente(UUID cliente, Collection<String> preferencias) {
        List<String> lista = new ArrayList<>();
        lista.add("c:" + cliente);
        preferencias.stream().sorted().forEach(p -> lista.add("p:" + p));
        return lista;
    }

    public static List<String> caracteristicasProduto(UUID produto, Collection<String> categorias, String indicacaoUso) {
        List<String> lista = new ArrayList<>();
        lista.add("i:" + produto);
        categorias.stream().sorted().forEach(c -> lista.add("cat:" + c));
        if (indicacaoUso != null && !indicacaoUso.isBlank()) {
            lista.add("uso:" + indicacaoUso);
        }
        return lista;
    }

    /* ---------- treinamento ---------- */

    public static Resultado treinar(List<Amostra> amostras,
                                    Map<UUID, List<String>> clientes,
                                    Map<UUID, List<String>> produtos) {
        Random aleatorio = new Random(SEMENTE);
        Map<String, double[]> fatores = new HashMap<>();
        Map<String, Double> vies = new HashMap<>();

        // inicialização em ordem determinística
        new TreeMap<>(clientes).values().forEach(c -> c.forEach(f -> fatores.computeIfAbsent(f, k -> vetorInicial(aleatorio))));
        new TreeMap<>(produtos).forEach((id, carac) -> {
            carac.forEach(f -> fatores.computeIfAbsent(f, k -> vetorInicial(aleatorio)));
            vies.put(id.toString(), 0.0);
        });

        List<UUID> idsProdutos = new ArrayList<>(new TreeSet<>(produtos.keySet()));
        Map<UUID, Set<UUID>> comInteracao = new HashMap<>();
        amostras.forEach(a -> comInteracao.computeIfAbsent(a.cliente(), k -> new HashSet<>()).add(a.produto()));

        List<Amostra> positivas = amostras.stream().filter(a -> a.rotulo() > 0.5).toList();
        double perdaInicial = 0;
        double perdaFinal = 0;
        int usadas = amostras.size();

        for (int epoca = 0; epoca < EPOCAS; epoca++) {
            List<Amostra> daEpoca = new ArrayList<>(amostras);
            for (Amostra positiva : positivas) {
                Set<UUID> vistos = comInteracao.get(positiva.cliente());
                if (vistos.size() >= idsProdutos.size()) {
                    continue;
                }
                for (int n = 0; n < NEGATIVAS_POR_POSITIVA; n++) {
                    UUID sorteado;
                    do {
                        sorteado = idsProdutos.get(aleatorio.nextInt(idsProdutos.size()));
                    } while (vistos.contains(sorteado));
                    daEpoca.add(new Amostra(positiva.cliente(), sorteado, 0.0, PESO_NEGATIVA_IMPLICITA));
                }
            }
            Collections.shuffle(daEpoca, aleatorio);
            usadas = daEpoca.size();

            double somaPerda = 0;
            double somaPesos = 0;
            for (Amostra a : daEpoca) {
                somaPerda += a.peso() * passo(a, clientes.get(a.cliente()), produtos.get(a.produto()), fatores, vies);
                somaPesos += a.peso();
            }
            double perda = somaPesos == 0 ? 0 : somaPerda / somaPesos;
            if (epoca == 0) {
                perdaInicial = perda;
            }
            perdaFinal = perda;
        }

        ModeloFatoracao modelo = new ModeloFatoracao(fatores, vies);
        double acuracia = modelo.auc(comInteracao, positivas, clientes, produtos, idsProdutos);
        return new Resultado(fatores, vies, usadas, perdaInicial, perdaFinal, acuracia);
    }

    /* um passo de gradiente para a amostra; devolve a perda antes do passo */
    private static double passo(Amostra a, List<String> carCliente, List<String> carProduto,
                                Map<String, double[]> fatores, Map<String, Double> vies) {
        double[] u = media(carCliente, fatores);
        double[] v = media(carProduto, fatores);
        String chaveVies = a.produto().toString();
        double b = vies.getOrDefault(chaveVies, 0.0);
        double p = sigmoide(b + produtoInterno(u, v));
        double perda = -(a.rotulo() * Math.log(p + 1e-9) + (1 - a.rotulo()) * Math.log(1 - p + 1e-9));
        double g = a.peso() * (p - a.rotulo());

        for (String f : carCliente) {
            double[] w = fatores.get(f);
            for (int k = 0; k < DIMENSOES; k++) {
                w[k] -= TAXA * (g * v[k] / carCliente.size() + REGULARIZACAO * w[k]);
            }
        }
        for (String f : carProduto) {
            double[] w = fatores.get(f);
            for (int k = 0; k < DIMENSOES; k++) {
                w[k] -= TAXA * (g * u[k] / carProduto.size() + REGULARIZACAO * w[k]);
            }
        }
        vies.put(chaveVies, b - TAXA * (g + REGULARIZACAO * b));
        return perda;
    }

    /* AUC no treino: chance de um produto comprado ou bem avaliado pelo cliente
       ficar à frente de um produto sem interação */
    private double auc(Map<UUID, Set<UUID>> comInteracao, List<Amostra> positivas,
                       Map<UUID, List<String>> clientes, Map<UUID, List<String>> produtos, List<UUID> idsProdutos) {
        long acertos = 0;
        long comparacoes = 0;
        Map<UUID, Set<UUID>> positivosPorCliente = new HashMap<>();
        positivas.forEach(a -> positivosPorCliente.computeIfAbsent(a.cliente(), k -> new HashSet<>()).add(a.produto()));
        for (var entrada : positivosPorCliente.entrySet()) {
            List<String> carCliente = clientes.get(entrada.getKey());
            Set<UUID> vistos = comInteracao.get(entrada.getKey());
            for (UUID positivo : entrada.getValue()) {
                double sp = pontuar(carCliente, positivo, produtos.get(positivo));
                for (UUID outro : idsProdutos) {
                    if (!vistos.contains(outro)) {
                        comparacoes++;
                        if (sp > pontuar(carCliente, outro, produtos.get(outro))) {
                            acertos++;
                        }
                    }
                }
            }
        }
        return comparacoes == 0 ? 1.0 : (double) acertos / comparacoes;
    }

    /* ---------- uso do modelo treinado ---------- */

    /* probabilidade (0 a 1) de o cliente se interessar pelo produto. Características
       que o modelo ainda não conhece (cliente ou preferência nova) ficam de fora. */
    public double pontuar(List<String> carCliente, UUID produto, List<String> carProduto) {
        double[] u = media(carCliente, fatores);
        double[] v = media(carProduto, fatores);
        return sigmoide(vies.getOrDefault(produto.toString(), 0.0) + produtoInterno(u, v));
    }

    /* ---------- auxiliares ---------- */

    private static double[] vetorInicial(Random aleatorio) {
        double[] v = new double[DIMENSOES];
        for (int k = 0; k < DIMENSOES; k++) {
            v[k] = aleatorio.nextGaussian() * 0.1;
        }
        return v;
    }

    private static double[] media(List<String> caracteristicas, Map<String, double[]> fatores) {
        double[] soma = new double[DIMENSOES];
        int conhecidas = 0;
        for (String f : caracteristicas) {
            double[] w = fatores.get(f);
            if (w != null) {
                conhecidas++;
                for (int k = 0; k < DIMENSOES; k++) {
                    soma[k] += w[k];
                }
            }
        }
        if (conhecidas > 0) {
            for (int k = 0; k < DIMENSOES; k++) {
                soma[k] /= conhecidas;
            }
        }
        return soma;
    }

    private static double produtoInterno(double[] a, double[] b) {
        double s = 0;
        for (int k = 0; k < DIMENSOES; k++) {
            s += a[k] * b[k];
        }
        return s;
    }

    private static double sigmoide(double x) {
        return 1.0 / (1.0 + Math.exp(-x));
    }
}
