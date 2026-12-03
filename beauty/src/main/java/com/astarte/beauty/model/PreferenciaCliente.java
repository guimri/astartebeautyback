package com.astarte.beauty.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.UUID;

/* RNF0044-IA - preferências declaradas pelo cliente. O DRS não define como
   elas são obtidas; decisão de projeto: o cliente as marca na aba "Preferências"
   da Minha Conta e o chatbot também as registra quando o cliente as menciona
   na conversa (origem PERFIL ou CHAT). São usadas no treinamento do modelo de
   recomendação como características do cliente. */
@Entity
@Table(name = "customer_preferencias",
        uniqueConstraints = @UniqueConstraint(columnNames = {"customer_id", "preferencia"}))
@Getter @Setter @NoArgsConstructor @AllArgsConstructor
public class PreferenciaCliente {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "customer_id", nullable = false)
    private Customer customer;

    @Column(nullable = false)
    private String preferencia;

    @Column(nullable = false)
    private String origem; // PERFIL ou CHAT

    @Column(nullable = false)
    private LocalDateTime data;
}
