package com.astarte.beauty.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/* Item de um pedido - snapshot do produto no momento da compra */
@Entity
@Table(name = "order_items")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor
public class OrderItem {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "order_id", nullable = false)
    private Order order;

    @Column(name = "product_id", nullable = false)
    private UUID productId;

    @Column(nullable = false)
    private String nome;

    @Column(nullable = false)
    private String marca;

    @ElementCollection
    @CollectionTable(name = "order_item_categorias", joinColumns = @JoinColumn(name = "order_item_id"))
    @Column(name = "categoria")
    private List<String> categorias;

    @Column(name = "preco_unitario", nullable = false)
    private BigDecimal precoUnitario;

    @Column(nullable = false)
    private int quantidade;

    @Column(name = "quantidade_trocada", nullable = false)
    private int quantidadeTrocada = 0;
}