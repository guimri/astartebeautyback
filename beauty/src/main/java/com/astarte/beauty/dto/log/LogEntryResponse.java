package com.astarte.beauty.dto.log;

import com.astarte.beauty.model.enums.OperacaoLog;

import java.time.LocalDateTime;
import java.util.UUID;

public record LogEntryResponse(
        UUID id,
        LocalDateTime dataHora,
        String usuario,
        String entidade,
        OperacaoLog operacao,
        String descricao,
        String dados
) {
}
