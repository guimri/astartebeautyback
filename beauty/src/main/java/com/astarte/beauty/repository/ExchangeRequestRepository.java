package com.astarte.beauty.repository;

import com.astarte.beauty.model.ExchangeRequest;
import com.astarte.beauty.model.enums.ExchangeStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ExchangeRequestRepository extends JpaRepository<ExchangeRequest, UUID> {
    List<ExchangeRequest> findByStatus(ExchangeStatus status);
    List<ExchangeRequest> findByCustomerId(UUID customerId);
}
