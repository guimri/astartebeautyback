package com.astarte.beauty.dto.order;

import com.astarte.beauty.dto.creditcard.CreditCardRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;
import java.util.UUID;

/* RF0036. Exatamente um dos dois deve ser informado: cartaoId (já cadastrado)
   ou novoCartao (RN0024/RN0025). Para o novo cartão, incorporarAoPerfil indica
   se ele deve ficar salvo no perfil do cliente ou ser usado só nesta compra. */
public record CardAllocationRequest(
        UUID cartaoId,
        @Valid CreditCardRequest novoCartao,
        Boolean incorporarAoPerfil,
        @NotNull(message = "Informe o valor a ser pago neste cartão")
        @Positive(message = "Valor deve ser maior que zero") BigDecimal valor
) {
    public boolean deveIncorporar() {
        return Boolean.TRUE.equals(incorporarAoPerfil);
    }
}
