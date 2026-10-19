package com.astarte.beauty.model;

import com.astarte.beauty.model.enums.ExchangeStatus;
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

/* RF0041-RF0045, RN0041-RN0043, RN0046 */
@Entity
@Table(name = "exchange_requests")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor
public class ExchangeRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, unique = true)
    private String numero;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "order_id", nullable = false)
    private Order order;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "customer_id", nullable = false)
    private Customer customer;

    @OneToMany(mappedBy = "exchangeRequest", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ExchangeItem> itens = new ArrayList<>();

    @Column(nullable = false)
    private BigDecimal valor;

    @Column(name = "compra_completa", nullable = false)
    private boolean compraCompleta;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ExchangeStatus status;

    @Column(name = "data_solicitacao", nullable = false)
    private LocalDateTime dataSolicitacao;

    @Column(name = "retornou_estoque")
    private Boolean retornouEstoque; // RF0044

    @Column(name = "cupom_gerado_id")
    private UUID cupomGeradoId; // RF0045
    @Column(name = "data_avaliacao")
    private LocalDateTime dataAvaliacao; // RF0042 - autorização ou negação
    @Column(name = "data_recebimento")
    private LocalDateTime dataRecebimento; // RF0044
}
