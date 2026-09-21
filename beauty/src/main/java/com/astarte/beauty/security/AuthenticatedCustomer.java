package com.astarte.beauty.security;

import com.astarte.beauty.model.Customer;
import lombok.Getter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;

/* Adapta a entidade Customer ao contrato de autenticação do Spring Security,
   mantendo o Customer acessível via @AuthenticationPrincipal nos controllers. */
@Getter
public class AuthenticatedCustomer implements UserDetails {

    private final Customer customer;

    public AuthenticatedCustomer(Customer customer) {
        this.customer = customer;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + customer.getPerfil().name()));
    }

    @Override
    public String getPassword() {
        return customer.getSenhaHash();
    }

    @Override
    public String getUsername() {
        return customer.getEmail();
    }

    @Override
    public boolean isEnabled() {
        return customer.isAtivo(); // RF0023 - cliente inativado não pode logar
    }
}
