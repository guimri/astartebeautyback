package com.astarte.beauty.dto.customer;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;

import java.time.LocalDate;
import java.util.List;

/* RN0026 - dados obrigatórios para o cadastro de um cliente.
   RN0021/RN0022 - endereço de cobrança e de entrega obrigatórios (validados no service,
   pois é uma regra que cruza os itens da lista de endereços). */
public record CustomerCreateRequest(
        @NotBlank(message = "Gênero é obrigatório") String genero,
        @NotBlank(message = "Nome é obrigatório") String nome,
        @NotNull(message = "Data de nascimento é obrigatória") @Past(message = "Data de nascimento deve estar no passado") LocalDate dataNascimento,
        @NotBlank(message = "CPF é obrigatório") String cpf,
        @Valid @NotNull(message = "Telefone é obrigatório") TelefoneDTO telefone,
        @NotBlank(message = "E-mail é obrigatório") @Email(message = "E-mail inválido") String email,
        @NotBlank(message = "Senha é obrigatória") String senha,
        @NotBlank(message = "Confirmação de senha é obrigatória") String confirmacaoSenha,
        @Valid @NotEmpty(message = "Informe ao menos um endereço") List<AddressDTO> enderecos
) {
}
