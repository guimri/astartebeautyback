package com.astarte.beauty.model;

import jakarta.persistence.Embeddable;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/* RN0011 - dimensões obrigatórias do produto */
@Embeddable
@Getter @Setter @NoArgsConstructor @AllArgsConstructor
public class Dimensoes {
    private Double altura;
    private Double largura;
    private Double profundidade;
    private Double peso;
}