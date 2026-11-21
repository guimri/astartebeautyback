package com.astarte.beauty.repository;

import com.astarte.beauty.model.Product;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/* JpaSpecificationExecutor habilita filtros combinados (RF0015) */
public interface ProductRepository extends JpaRepository<Product, UUID>, JpaSpecificationExecutor<Product> {
    Optional<Product> findByCodigo(String codigo);
    Optional<Product> findByCodigoBarras(String codigoBarras);
    boolean existsByCodigoBarras(String codigoBarras);

    /* RNF0044-IA - catálogo que o chatbot pode recomendar */
    @Query("select distinct p from Product p left join fetch p.categorias where p.ativo = true order by p.nome")
    List<Product> ativosComCategorias();

    @Query("select max(p.codigo) from Product p")
    Optional<String> findMaxCodigo();
}
