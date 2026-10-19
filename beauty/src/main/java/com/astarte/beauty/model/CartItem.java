package com.astarte.beauty.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.UUID;

/* RF0031/RF0032/RN0031 - item no carrinho de compra do cliente */
@Entity
@Table(name = "cart_items")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor
public class CartItem {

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

    @Column(name = "adicionado_em", nullable = false)
    private LocalDateTime adicionadoEm;
    @Column(name = "aviso_expiracao_enviado")
    private Boolean avisoExpiracaoEnviado = false; // RN0044 - aviso antes do fim do bloqueio já enviado
}
