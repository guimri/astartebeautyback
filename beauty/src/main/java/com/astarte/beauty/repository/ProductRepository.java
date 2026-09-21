package com.astarte.beauty.repository;

import com.astarte.beauty.model.Product;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.Optional;
import java.util.UUID;

/* JpaSpecificationExecutor habilita filtros combinados (RF0015) */
public interface ProductRepository extends JpaRepository<Product, UUID>, JpaSpecificationExecutor<Product> {
    Optional<Product> findByCodigo(String codigo);
    Optional<Product> findByCodigoBarras(String codigoBarras);
}
