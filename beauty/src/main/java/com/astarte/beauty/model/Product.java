package com.astarte.beauty.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/* RN0011 - dados obrigatórios do produto */
@Entity
@Table(name = "products")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor
public class Product {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, unique = true, length = 20)
    private String codigo; // RNF0021

    @Column(nullable = false)
    private String nome;

    @Column(nullable = false)
    private String marca;

    @ElementCollection
    @CollectionTable(name = "product_categorias", joinColumns = @JoinColumn(name = "product_id"))
    @Column(name = "categoria")
    private List<String> categorias; // RN0012 - produto pode ter mais de uma categoria

    @Column(name = "tipo_produto", nullable = false)
    private String tipoProduto;

    @Column(nullable = false)
    private String fabricante;

    @Column(columnDefinition = "TEXT")
    private String descricao;

    private String volume;

    @Column(name = "indicacao_uso")
    private String indicacaoUso;

    @Embedded
    private Dimensoes dimensoes;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "grupo_precificacao_id", nullable = false)
    private GrupoPrecificacao grupoPrecificacao; // RN0013

    @Column(name = "codigo_barras", nullable = false, unique = true)
    private String codigoBarras;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal custo;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal preco; // RN0013/RN0014

    @Column(nullable = false)
    private int estoque = 0;

    @Column(nullable = false)
    private int reservado = 0; // RN0031 - reservado por itens em carrinho

    @Column(nullable = false)
    private boolean ativo = true;

    @Embedded
    private MotivoStatus motivoStatus;

    private String imagem;
}