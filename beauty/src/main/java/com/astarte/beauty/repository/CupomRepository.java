package com.astarte.beauty.repository;

import com.astarte.beauty.model.Cupom;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CupomRepository extends JpaRepository<Cupom, UUID> {
    List<Cupom> findByCustomerIdAndUsadoFalse(UUID customerId);
    List<Cupom> findByCustomerIdAndUsadoFalseAndValidadeGreaterThanEqualOrderByValorDesc(UUID customerId, LocalDateTime agora);
    Optional<Cupom> findByCodigo(String codigo);
}
