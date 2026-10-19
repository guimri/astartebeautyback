package com.astarte.beauty.repository;

import com.astarte.beauty.model.ExchangeRequest;
import com.astarte.beauty.model.enums.ExchangeStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ExchangeRequestRepository extends JpaRepository<ExchangeRequest, UUID> {
    List<ExchangeRequest> findByStatus(ExchangeStatus status);
    List<ExchangeRequest> findByCustomerId(UUID customerId);
    List<ExchangeRequest> findByCustomerIdOrderByDataSolicitacaoDesc(UUID customerId);
    List<ExchangeRequest> findAllByOrderByDataSolicitacaoDesc();
    List<ExchangeRequest> findByStatusInOrderByDataSolicitacaoDesc(List<ExchangeStatus> status);
    List<ExchangeRequest> findByOrderId(UUID orderId);

    @Query("select max(e.numero) from ExchangeRequest e")
    Optional<String> findMaxNumero();
}
