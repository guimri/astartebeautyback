package com.astarte.beauty.dto.recomendacao;

import com.astarte.beauty.model.ModeloRecomendacao;

import java.time.LocalDateTime;

/* RNF0044-IA item 3 - versão do modelo: dados usados e resultado do treino */
public record ModeloResponse(
        int versao,
        LocalDateTime dataTreino,
        String motivo,
        String responsavel,
        int clientes,
        int produtos,
        int pedidos,
        int itensVendidos,
        int feedbacksUteis,
        int feedbacksNaoUteis,
        int preferencias,
        int amostras,
        int epocas,
        int dimensoes,
        double perdaInicial,
        double perdaFinal,
        double acuracia,
        long duracaoMs
) {
    public static ModeloResponse de(ModeloRecomendacao m) {
        return new ModeloResponse(m.getVersao(), m.getDataTreino(), m.getMotivo(), m.getResponsavel(), m.getClientes(),
                m.getProdutos(), m.getPedidos(), m.getItensVendidos(), m.getFeedbacksUteis(), m.getFeedbacksNaoUteis(),
                m.getPreferencias(), m.getAmostras(), m.getEpocas(), m.getDimensoes(), m.getPerdaInicial(),
                m.getPerdaFinal(), m.getAcuracia(), m.getDuracaoMs());
    }
}
