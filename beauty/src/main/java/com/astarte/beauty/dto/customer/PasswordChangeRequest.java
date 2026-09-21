package com.astarte.beauty.dto.customer;

import jakarta.validation.constraints.NotBlank;

/* RF0028 - alteração apenas de senha, sem tocar no resto do cadastro.
   RNF0031/RNF0032 - força e confirmação validadas no service. */
public record PasswordChangeRequest(
        @NotBlank(message = "Senha atual é obrigatória") String senhaAtual,
        @NotBlank(message = "Nova senha é obrigatória") String novaSenha,
        @NotBlank(message = "Confirmação da nova senha é obrigatória") String confirmacaoNovaSenha
) {
}
