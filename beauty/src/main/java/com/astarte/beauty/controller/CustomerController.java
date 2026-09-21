package com.astarte.beauty.controller;

import com.astarte.beauty.dto.customer.CustomerCreateRequest;
import com.astarte.beauty.dto.customer.CustomerResponse;
import com.astarte.beauty.dto.customer.CustomerUpdateRequest;
import com.astarte.beauty.dto.customer.PasswordChangeRequest;
import com.astarte.beauty.model.enums.Perfil;
import com.astarte.beauty.service.CustomerService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/clientes")
@RequiredArgsConstructor
public class CustomerController {

    private final CustomerService customerService;

    /* RF0021 */
    @PostMapping
    public ResponseEntity<CustomerResponse> cadastrar(@Valid @RequestBody CustomerCreateRequest request) {
        CustomerResponse response = customerService.criar(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    /* RF0024 */
    @GetMapping
    public ResponseEntity<List<CustomerResponse>> buscar(
            @RequestParam(required = false) String nome,
            @RequestParam(required = false) String email,
            @RequestParam(required = false) String cpf,
            @RequestParam(required = false) String codigo,
            @RequestParam(required = false) Boolean ativo,
            @RequestParam(required = false) Perfil perfil
    ) {
        return ResponseEntity.ok(customerService.buscar(nome, email, cpf, codigo, ativo, perfil));
    }

    @GetMapping("/{id}")
    public ResponseEntity<CustomerResponse> buscarPorId(@PathVariable UUID id) {
        return ResponseEntity.ok(customerService.buscarPorId(id));
    }

    /* RF0022 */
    @PutMapping("/{id}")
    public ResponseEntity<CustomerResponse> alterar(
            @PathVariable UUID id,
            @Valid @RequestBody CustomerUpdateRequest request
    ) {
        return ResponseEntity.ok(customerService.alterar(id, request));
    }

    /* RF0028 */
    @PatchMapping("/{id}/senha")
    public ResponseEntity<Void> alterarSenha(
            @PathVariable UUID id,
            @Valid @RequestBody PasswordChangeRequest request
    ) {
        customerService.alterarSenha(id, request);
        return ResponseEntity.noContent().build();
    }

    /* RF0023 */
    @PatchMapping("/{id}/inativar")
    public ResponseEntity<CustomerResponse> inativar(@PathVariable UUID id) {
        return ResponseEntity.ok(customerService.inativar(id));
    }

    /* Exclusão real, guardada pela regra de pedidos vinculados no service */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> excluir(@PathVariable UUID id) {
        customerService.excluir(id);
        return ResponseEntity.noContent().build();
    }
}
