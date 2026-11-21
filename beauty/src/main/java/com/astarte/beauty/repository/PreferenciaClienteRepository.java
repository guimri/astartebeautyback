package com.astarte.beauty.repository;

import com.astarte.beauty.model.PreferenciaCliente;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface PreferenciaClienteRepository extends JpaRepository<PreferenciaCliente, UUID> {
    List<PreferenciaCliente> findByCustomerIdOrderByPreferencia(UUID customerId);
}
