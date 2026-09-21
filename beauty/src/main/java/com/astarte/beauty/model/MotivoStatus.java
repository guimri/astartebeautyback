package com.astarte.beauty.model;

import com.astarte.beauty.model.enums.StatusOperacaoMotivo;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/* RN0015/RN0016/RN0017 - motivo de ativação/inativação (manual ou automática) */
@Embeddable
@Getter @Setter @NoArgsConstructor @AllArgsConstructor
public class MotivoStatus {

    @Enumerated(EnumType.STRING)
    private StatusOperacaoMotivo operacao;

    private String categoria;
    private String justificativa;
    private LocalDateTime data;
    private boolean automatico;
}