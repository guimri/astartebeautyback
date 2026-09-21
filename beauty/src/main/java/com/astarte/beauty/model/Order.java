package com.astarte.beauty.model;

import com.astarte.beauty.model.enums.OrderStatus;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/* RF0033-RF0040, RN0037-RN0040 */
@Entity
@Table(name = "orders")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor
public class Order {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "numero_pedido", nullable = false, unique = true)
    private String numero;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "customer_id", nullable = false)
    private Customer customer;

    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<OrderItem> itens = new ArrayList<>();

    @Embedded
    private EnderecoSnapshot enderecoEntrega; // RF0035

    @Column(nullable = false)
    private BigDecimal subtotal;

    @Column(nullable = false)
    private BigDecimal frete; // RF0034

    @Column(nullable = false)
    private BigDecimal total;

    @ElementCollection
    @CollectionTable(name = "order_cupons_aplicados", joinColumns = @JoinColumn(name = "order_id"))
    private List<CupomAplicado> cupons = new ArrayList<>();

    @ElementCollection
    @CollectionTable(name = "order_cartoes_aplicados", joinColumns = @JoinColumn(name = "order_id"))
    private List<CartaoAplicado> cartoes = new ArrayList<>();

    @Column(name = "cupom_troca_gerado_id")
    private UUID cupomTrocaGeradoId; // RN0036

    @Embedded
    private Autorizacao autorizacao; // RN0037/RN0038

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private OrderStatus status;

    @Column(name = "data_criacao", nullable = false)
    private LocalDateTime dataCriacao;

    @ElementCollection
    @CollectionTable(name = "order_historico_status", joinColumns = @JoinColumn(name = "order_id"))
    private List<HistoricoStatus> historico = new ArrayList<>();
}
