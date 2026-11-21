package com.astarte.beauty.controller;

import com.astarte.beauty.dto.auth.LoginRequest;
import com.astarte.beauty.dto.auth.LoginResponse;
import com.astarte.beauty.dto.customer.CustomerResponse;
import com.astarte.beauty.security.AuthenticatedCustomer;
import com.astarte.beauty.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(authService.login(request));
    }

    /* RNF0033 - usuário do token enviado: o front restaura a sessão ao recarregar
       a página (F5). Token ausente, vencido ou inválido -> 401. */
    @GetMapping("/me")
    public ResponseEntity<CustomerResponse> usuarioAtual(@AuthenticationPrincipal AuthenticatedCustomer usuario) {
        if (usuario == null) {
            throw new BadCredentialsException("Sessão expirada. Entre novamente.");
        }
        return ResponseEntity.ok(authService.usuarioAtual(usuario.getCustomer().getId()));
    }
}