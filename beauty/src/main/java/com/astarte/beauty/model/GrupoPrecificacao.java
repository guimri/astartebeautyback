package com.astarte.beauty.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.UUID;

/* RN0013/RN0014 - grupo de precificação (define a margem de lucro) */
@Entity
@Table(name = "grupos_precificacao")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor
public class GrupoPrecificacao {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, unique = true)
    private String nome;

    @Column(nullable = false)
    private double margem;
}
