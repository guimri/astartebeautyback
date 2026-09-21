package com.astarte.beauty.model;

import com.astarte.beauty.model.enums.TipoEndereco;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;
import java.util.UUID;

/* RN0023 - composição do registro de endereços */
@Entity
@Table(name = "addresses")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor
public class Address {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "customer_id", nullable = false)
    private Customer customer;

    @Column(name = "nome_endereco", nullable = false)
    private String nomeEndereco;

    @ElementCollection(targetClass = TipoEndereco.class)
    @Enumerated(EnumType.STRING)
    @CollectionTable(name = "address_tipos", joinColumns = @JoinColumn(name = "address_id"))
    @Column(name = "tipo")
    private List<TipoEndereco> tipos;

    @Column(name = "tipo_residencia", nullable = false)
    private String tipoResidencia;

    @Column(name = "tipo_logradouro", nullable = false)
    private String tipoLogradouro;

    @Column(nullable = false)
    private String logradouro;

    @Column(nullable = false)
    private String numero;

    @Column(nullable = false)
    private String bairro;

    @Column(nullable = false, length = 9)
    private String cep;

    @Column(nullable = false)
    private String cidade;

    @Column(nullable = false)
    private String estado;

    @Column(nullable = false)
    private String pais;

    private String observacoes;
}
