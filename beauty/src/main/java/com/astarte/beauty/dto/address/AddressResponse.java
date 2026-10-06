package com.astarte.beauty.dto.address;

import com.astarte.beauty.model.enums.TipoEndereco;

import java.util.List;
import java.util.UUID;

public record AddressResponse(
        UUID id,
        String nomeEndereco,
        List<TipoEndereco> tipos,
        String tipoResidencia,
        String tipoLogradouro,
        String logradouro,
        String numero,
        String bairro,
        String cep,
        String cidade,
        String estado,
        String pais,
        String observacoes
) {
}