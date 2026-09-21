package com.astarte.beauty.dto.customer;

import com.astarte.beauty.model.enums.TipoEndereco;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;

import java.util.List;
import java.util.UUID;

/* RN0023 - composição obrigatória do endereço */
public record AddressDTO(
        UUID id,
        @NotBlank(message = "Nome do endereço é obrigatório") String nomeEndereco,
        @NotEmpty(message = "Informe ao menos um tipo de endereço") List<TipoEndereco> tipos,
        @NotBlank(message = "Tipo de residência é obrigatório") String tipoResidencia,
        @NotBlank(message = "Tipo de logradouro é obrigatório") String tipoLogradouro,
        @NotBlank(message = "Logradouro é obrigatório") String logradouro,
        @NotBlank(message = "Número é obrigatório") String numero,
        @NotBlank(message = "Bairro é obrigatório") String bairro,
        @NotBlank(message = "CEP é obrigatório") String cep,
        @NotBlank(message = "Cidade é obrigatória") String cidade,
        @NotBlank(message = "Estado é obrigatório") String estado,
        @NotBlank(message = "País é obrigatório") String pais,
        String observacoes
) {
}
