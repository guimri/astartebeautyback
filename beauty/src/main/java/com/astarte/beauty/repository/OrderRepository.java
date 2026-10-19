package com.astarte.beauty.repository;

import com.astarte.beauty.model.Order;
import com.astarte.beauty.model.enums.OrderStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface OrderRepository extends JpaRepository<Order, UUID> {
    List<Order> findByCustomerId(UUID customerId);
    List<Order> findByCustomerIdOrderByDataCriacaoDesc(UUID customerId);
    List<Order> findByStatus(OrderStatus status);
    List<Order> findAllByOrderByDataCriacaoDesc();
    List<Order> findByStatusOrderByDataCriacaoDesc(OrderStatus status);
    List<Order> findByStatusAndDataCriacaoBefore(OrderStatus status, LocalDateTime limite);
    Optional<Order> findByNumero(String numero);

    @Query("select max(o.numero) from Order o")
    Optional<String> findMaxNumero();
}
