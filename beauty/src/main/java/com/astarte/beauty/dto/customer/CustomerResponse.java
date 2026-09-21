package com.astarte.beauty.dto.customer;

import com.astarte.beauty.model.enums.Perfil;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/* Nunca expõe senhaHash nem dados de cartão de crédito */
public record CustomerResponse(
        UUID id,
        String codigo,
        Perfil perfil,
        String nome,
        String genero,
        LocalDate dataNascimento,
        String cpf,
        TelefoneDTO telefone,
        String email,
        boolean ativo,
        int ranking,
        List<AddressDTO> enderecos
) {
}
