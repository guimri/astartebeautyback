package com.astarte.beauty.dto.creditcard;

import java.util.UUID;

/* Nunca expõe o número completo nem o CVV - apenas os últimos 4 dígitos,
   suficiente para o cliente reconhecer o cartão na hora de escolher no checkout. */
public record CreditCardResponse(
        UUID id,
        String ultimosDigitos,
        String nomeTitular,
        String bandeira,
        String validade,
        boolean preferencial
) {
}
