package com.astarte.beauty.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/* RNF0044-IA itens 2 e 3 - cada pergunta do cliente ao chatbot e a resposta
   da IA, com os produtos sugeridos e a avaliação do cliente (útil / não útil).
   As avaliações são dados de treinamento do modelo de recomendação. */
@Entity
@Table(name = "chat_interacoes")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor
public class ChatInteracao {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "customer_id", nullable = false)
    private Customer customer;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String pergunta;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String resposta;

    @Column(name = "alerta_seguranca", columnDefinition = "TEXT")
    private String alertaSeguranca; // orientação dada quando o pedido envolvia risco

    @ElementCollection
    @CollectionTable(name = "chat_interacao_produtos", joinColumns = @JoinColumn(name = "interacao_id"))
    @OrderColumn(name = "posicao")
    @Column(name = "product_id")
    private List<UUID> produtosSugeridos = new ArrayList<>();

    @Column(name = "modelo_versao")
    private Integer modeloVersao; // versão do modelo treinado que ranqueou as sugestões

    @Column(name = "modelo_ia", nullable = false)
    private String modeloIa; // modelo do Gemini que gerou a resposta

    @Column(name = "data_hora", nullable = false)
    private LocalDateTime dataHora;

    private Boolean util; // null enquanto o cliente não avaliou

    @Column(name = "data_avaliacao")
    private LocalDateTime dataAvaliacao;
}
