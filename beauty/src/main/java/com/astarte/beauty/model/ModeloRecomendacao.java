package com.astarte.beauty.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.UUID;

/* RNF0044-IA item 3 - cada treinamento do modelo de recomendação gera uma
   versão, com os dados utilizados, o resultado do treino e os parâmetros
   aprendidos (fatores latentes), usados nas recomendações do chatbot. */
@Entity
@Table(name = "modelos_recomendacao")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor
public class ModeloRecomendacao {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, unique = true)
    private int versao;

    @Column(name = "data_treino", nullable = false)
    private LocalDateTime dataTreino;

    @Column(nullable = false)
    private String motivo; // INICIAL, NOVOS_DADOS, FEEDBACK, PREFERENCIAS, MANUAL

    @Column(nullable = false)
    private String responsavel;

    /* dados utilizados */
    private int clientes;
    private int produtos;
    private int pedidos;
    @Column(name = "itens_vendidos")
    private int itensVendidos;
    @Column(name = "feedbacks_uteis")
    private int feedbacksUteis;
    @Column(name = "feedbacks_nao_uteis")
    private int feedbacksNaoUteis;
    @Column(name = "preferencias_clientes")
    private int preferencias;

    /* procedimento e resultado */
    private int amostras;
    private int epocas;
    private int dimensoes;
    @Column(name = "perda_inicial")
    private double perdaInicial;
    @Column(name = "perda_final")
    private double perdaFinal;
    private double acuracia; // AUC: chance de um item com interação positiva ficar à frente de um sem interação
    @Column(name = "duracao_ms")
    private long duracaoMs;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String assinatura; // resumo dos dados, para saber se há dados novos

    @Column(nullable = false, columnDefinition = "TEXT")
    private String parametros; // fatores aprendidos (JSON)
}
