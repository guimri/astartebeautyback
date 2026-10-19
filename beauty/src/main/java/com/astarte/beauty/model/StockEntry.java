package com.astarte.beauty.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

/* RN0050/RN0051/RN0061/RN0062/RNF0064 - entrada em estoque */
@Entity
@Table(name = "stock_entries")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor
public class StockEntry {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @Column(nullable = false)
    private int quantidade; // RN0061 - não pode ser zero

    @Column(name = "valor_custo", nullable = false)
    private BigDecimal valorCusto; // RN0062

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "fornecedor_id")
    private Fornecedor fornecedor; // obrigatório na compra (RN0050); vazio na reentrada por troca (RF0054)

    @Column(name = "data_entrada", nullable = false)
    private LocalDateTime dataEntrada; // RNF0064

    @Column(nullable = false, length = 10)
    private String origem; // "COMPRA" ou "TROCA"
}