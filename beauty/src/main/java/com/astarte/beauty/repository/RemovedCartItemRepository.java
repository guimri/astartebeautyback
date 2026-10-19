package com.astarte.beauty.repository;

import com.astarte.beauty.model.RemovedCartItem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface RemovedCartItemRepository extends JpaRepository<RemovedCartItem, UUID> {
    List<RemovedCartItem> findByCustomerId(UUID customerId);
    List<RemovedCartItem> findByCustomerIdOrderByDataDesc(UUID customerId);
    void deleteByCustomerId(UUID customerId);
    void deleteByCustomerIdAndProductId(UUID customerId, UUID productId);
}
