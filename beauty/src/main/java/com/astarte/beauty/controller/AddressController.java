package com.astarte.beauty.controller;

import com.astarte.beauty.dto.address.AddressRequest;
import com.astarte.beauty.dto.address.AddressResponse;
import com.astarte.beauty.service.AddressService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/clientes/{clienteId}/enderecos")
@RequiredArgsConstructor
public class AddressController {

    private final AddressService addressService;

    @GetMapping
    public ResponseEntity<List<AddressResponse>> listar(@PathVariable UUID clienteId) {
        return ResponseEntity.ok(addressService.listar(clienteId));
    }

    @PostMapping
    public ResponseEntity<AddressResponse> adicionar(
            @PathVariable UUID clienteId,
            @Valid @RequestBody AddressRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(addressService.adicionar(clienteId, request));
    }

    @PutMapping("/{enderecoId}")
    public ResponseEntity<AddressResponse> alterar(
            @PathVariable UUID clienteId,
            @PathVariable UUID enderecoId,
            @Valid @RequestBody AddressRequest request
    ) {
        return ResponseEntity.ok(addressService.alterar(clienteId, enderecoId, request));
    }

    @DeleteMapping("/{enderecoId}")
    public ResponseEntity<Void> excluir(@PathVariable UUID clienteId, @PathVariable UUID enderecoId) {
        addressService.excluir(clienteId, enderecoId);
        return ResponseEntity.noContent().build();
    }
}
