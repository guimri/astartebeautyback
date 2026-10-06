package com.astarte.beauty.dto.creditcard;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

/* RN0024 - composição obrigatória do cartão.
   RN0025 - bandeira validada contra a lista de bandeiras registradas (no service). */
public record CreditCardRequest(
        @NotBlank(message = "Número do cartão é obrigatório")
        @Pattern(regexp = "\\d{13,19}", message = "Número do cartão deve ter entre 13 e 19 dígitos")
        String numero,
        @NotBlank(message = "Nome impresso no cartão é obrigatório") String nomeTitular,
        @NotBlank(message = "Bandeira é obrigatória") String bandeira,
        @NotBlank(message = "Código de segurança é obrigatório")
        @Pattern(regexp = "\\d{3,4}", message = "Código de segurança inválido")
        String cvv,
        @NotBlank(message = "Validade é obrigatória") String validade,
        Boolean preferencial
) {
}