package com.astarte.beauty.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.UUID;

/* RN0024/RN0025 - composição e bandeira do cartão */
@Entity
@Table(name = "credit_cards")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor
public class CreditCard {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "customer_id", nullable = false)
    private Customer customer;

    @Column(nullable = false)
    private String numero; // idealmente tokenizado/mascarado antes de persistir

    @Column(name = "nome_titular", nullable = false)
    private String nomeTitular;

    @Column(nullable = false)
    private String bandeira;

    @Column(nullable = false, length = 4)
    private String cvv;

    @Column(nullable = false, length = 7)
    private String validade;

    @Column(nullable = false)
    private boolean preferencial = false;
}