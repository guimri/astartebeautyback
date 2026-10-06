package com.astarte.beauty.dto.order;

public record EnderecoSnapshotResponse(
        String nomeEndereco,
        String tipoResidencia,
        String tipoLogradouro,
        String logradouro,
        String numero,
        String bairro,
        String cep,
        String cidade,
        String estado,
        String pais
) {
}
