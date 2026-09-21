package com.astarte.beauty.repository;

import com.astarte.beauty.model.Customer;
import com.astarte.beauty.model.enums.Perfil;
import org.springframework.data.jpa.domain.Specification;

/* RF0024 - todos os campos de identificação do cliente podem ser usados como
   filtro, combinados ou isolados. */
public class CustomerSpecifications {

    private CustomerSpecifications() {
    }

    public static Specification<Customer> nomeContem(String nome) {
        return (root, query, cb) ->
                nome == null || nome.isBlank() ? null
                        : cb.like(cb.lower(root.get("nome")), "%" + nome.toLowerCase() + "%");
    }

    public static Specification<Customer> emailContem(String email) {
        return (root, query, cb) ->
                email == null || email.isBlank() ? null
                        : cb.like(cb.lower(root.get("email")), "%" + email.toLowerCase() + "%");
    }

    public static Specification<Customer> cpfIgual(String cpf) {
        return (root, query, cb) -> cpf == null || cpf.isBlank() ? null : cb.equal(root.get("cpf"), cpf);
    }

    public static Specification<Customer> codigoIgual(String codigo) {
        return (root, query, cb) -> codigo == null || codigo.isBlank() ? null : cb.equal(root.get("codigo"), codigo);
    }

    public static Specification<Customer> ativoIgual(Boolean ativo) {
        return (root, query, cb) -> ativo == null ? null : cb.equal(root.get("ativo"), ativo);
    }

    public static Specification<Customer> perfilIgual(Perfil perfil) {
        return (root, query, cb) -> perfil == null ? null : cb.equal(root.get("perfil"), perfil);
    }
}
