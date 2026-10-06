package com.astarte.beauty.controller;

import com.astarte.beauty.dto.creditcard.CreditCardRequest;
import com.astarte.beauty.dto.creditcard.CreditCardResponse;
import com.astarte.beauty.service.CreditCardService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/clientes/{clienteId}/cartoes")
@RequiredArgsConstructor
public class CreditCardController {

    private final CreditCardService creditCardService;

    @GetMapping
    public ResponseEntity<List<CreditCardResponse>> listar(@PathVariable UUID clienteId) {
        return ResponseEntity.ok(creditCardService.listar(clienteId));
    }

    @PostMapping
    public ResponseEntity<CreditCardResponse> adicionar(
            @PathVariable UUID clienteId,
            @Valid @RequestBody CreditCardRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(creditCardService.adicionar(clienteId, request));
    }

    @PatchMapping("/{cartaoId}/preferencial")
    public ResponseEntity<CreditCardResponse> definirPreferencial(
            @PathVariable UUID clienteId,
            @PathVariable UUID cartaoId
    ) {
        return ResponseEntity.ok(creditCardService.definirPreferencial(clienteId, cartaoId));
    }

    @DeleteMapping("/{cartaoId}")
    public ResponseEntity<Void> excluir(@PathVariable UUID clienteId, @PathVariable UUID cartaoId) {
        creditCardService.excluir(clienteId, cartaoId);
        return ResponseEntity.noContent().build();
    }
}
