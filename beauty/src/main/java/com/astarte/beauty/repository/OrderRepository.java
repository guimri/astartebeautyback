package com.astarte.beauty.repository;

import com.astarte.beauty.model.Order;
import com.astarte.beauty.model.enums.OrderStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface OrderRepository extends JpaRepository<Order, UUID> {
    List<Order> findByCustomerId(UUID customerId);
    List<Order> findByStatus(OrderStatus status);
    Optional<Order> findByNumero(String numero);
}