package com.astarte.beauty.dto.order;

import com.astarte.beauty.dto.address.AddressRequest;
import jakarta.validation.Valid;

import java.util.List;
import java.util.UUID;

/* RF0033, RF0038, RF0035. Exatamente um dos dois deve ser informado:
   enderecoId (já cadastrado) ou novoEndereco (RN0023). Para o novo endereço,
   incorporarEnderecoAoPerfil indica se ele deve ficar salvo no perfil do
   cliente ou ser usado só nesta compra. O frete é calculado no servidor. */
public record CheckoutRequest(
        UUID enderecoId,
        @Valid AddressRequest novoEndereco,
        Boolean incorporarEnderecoAoPerfil,
        List<UUID> cupomIds,
        @Valid List<CardAllocationRequest> alocacoesCartao
) {
    public boolean deveIncorporarEndereco() {
        return Boolean.TRUE.equals(incorporarEnderecoAoPerfil);
    }
}
