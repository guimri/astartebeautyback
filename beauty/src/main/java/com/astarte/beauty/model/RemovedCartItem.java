package com.astarte.beauty.model;

import com.astarte.beauty.model.enums.MotivoRemocao;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.UUID;

/* RNF0042 - itens retirados do carrinho continuam visíveis ao cliente */
@Entity
@Table(name = "removed_cart_items")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor
public class RemovedCartItem {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "customer_id", nullable = false)
    private Customer customer;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @Column(nullable = false)
    private int quantidade;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private MotivoRemocao motivo;

    @Column(nullable = false)
    private LocalDateTime data;
}
