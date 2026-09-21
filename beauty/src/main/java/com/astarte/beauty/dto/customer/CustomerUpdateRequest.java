package com.astarte.beauty.dto.customer;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;

import java.time.LocalDate;

/* RF0022 - alteração de dados cadastrais (não inclui senha, que tem fluxo próprio
   por causa do RF0028, nem CPF, que não deve ser alterável após o cadastro). */
public record CustomerUpdateRequest(
        @NotBlank(message = "Gênero é obrigatório") String genero,
        @NotBlank(message = "Nome é obrigatório") String nome,
        @NotNull(message = "Data de nascimento é obrigatória") @Past(message = "Data de nascimento deve estar no passado") LocalDate dataNascimento,
        @Valid @NotNull(message = "Telefone é obrigatório") TelefoneDTO telefone,
        @NotBlank(message = "E-mail é obrigatório") @Email(message = "E-mail inválido") String email
) {
}
