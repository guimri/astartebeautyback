package com.astarte.beauty.controller;

import com.astarte.beauty.dto.shipping.ShippingQuoteResponse;
import com.astarte.beauty.exception.BusinessException;
import com.astarte.beauty.service.ShippingService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequiredArgsConstructor
public class ShippingController {

    private final ShippingService shippingService;

    /* RF0034 - informe enderecoId (endereço do perfil) OU cep (novo endereço) */
    @GetMapping("/api/clientes/{clienteId}/frete")
    public ResponseEntity<ShippingQuoteResponse> calcular(
            @PathVariable UUID clienteId,
            @RequestParam(required = false) UUID enderecoId,
            @RequestParam(required = false) String cep
    ) {
        if ((enderecoId == null) == (cep == null)) {
            throw new BusinessException("Informe um endereço cadastrado ou um CEP para calcular o frete.");
        }
        return ResponseEntity.ok(enderecoId != null
                ? shippingService.calcular(clienteId, enderecoId)
                : shippingService.calcularPorCep(clienteId, cep));
    }
}
