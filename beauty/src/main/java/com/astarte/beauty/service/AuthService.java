package com.astarte.beauty.service;

import com.astarte.beauty.dto.auth.LoginRequest;
import com.astarte.beauty.dto.auth.LoginResponse;
import com.astarte.beauty.mapper.CustomerMapper;
import com.astarte.beauty.model.Customer;
import com.astarte.beauty.repository.CustomerRepository;
import com.astarte.beauty.security.JwtService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final CustomerRepository customerRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final CustomerMapper customerMapper;

    @Transactional(readOnly = true)
    public LoginResponse login(LoginRequest request) {
        Customer customer = customerRepository.findByEmail(request.email())
                .orElseThrow(() -> new BadCredentialsException("E-mail ou senha inválidos."));

        if (!passwordEncoder.matches(request.senha(), customer.getSenhaHash())) {
            throw new BadCredentialsException("E-mail ou senha inválidos.");
        }

        if (!customer.isAtivo()) {
            throw new DisabledException("Este cadastro está inativo."); // RF0023
        }

        String token = jwtService.generateToken(customer.getEmail(), Map.of("perfil", customer.getPerfil().name()));

        return new LoginResponse(token, customerMapper.toResponse(customer));
    }
}
