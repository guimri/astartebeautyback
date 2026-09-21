package com.astarte.beauty.repository;

import com.astarte.beauty.model.CreditCard;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface CreditCardRepository extends JpaRepository<CreditCard, UUID> {
    List<CreditCard> findByCustomerId(UUID customerId);
}
