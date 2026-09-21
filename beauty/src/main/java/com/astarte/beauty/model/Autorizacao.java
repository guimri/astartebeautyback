package com.astarte.beauty.model;

import jakarta.persistence.Embeddable;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/* RN0037/RN0038 - retorno da validação do pagamento pela operadora */
@Embeddable
@Getter @Setter @NoArgsConstructor @AllArgsConstructor
public class Autorizacao {
    private Boolean aprovado;
    private String mensagem;
    private LocalDateTime data;
}
