package com.astarte.beauty.model;

import jakarta.persistence.Embeddable;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/* Cópia congelada do endereço no momento da compra (RF0034/RF0035).
   Não referenciamos o Address original pois ele pode ser alterado ou
   removido depois, e o pedido precisa manter o endereço usado na entrega. */
@Embeddable
@Getter @Setter @NoArgsConstructor @AllArgsConstructor
public class EnderecoSnapshot {
    private String nomeEndereco;
    private String tipoResidencia;
    private String tipoLogradouro;
    private String logradouro;
    private String numero;
    private String bairro;
    private String cep;
    private String cidade;
    private String estado;
    private String pais;
    private String observacoes;
}
