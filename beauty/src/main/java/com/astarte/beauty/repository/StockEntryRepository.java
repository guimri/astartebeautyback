package com.astarte.beauty.repository;

import com.astarte.beauty.model.StockEntry;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface StockEntryRepository extends JpaRepository<StockEntry, UUID> {
    List<StockEntry> findByProductId(UUID productId);
}
