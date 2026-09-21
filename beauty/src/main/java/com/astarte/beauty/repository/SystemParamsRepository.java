package com.astarte.beauty.repository;

import com.astarte.beauty.model.SystemParams;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface SystemParamsRepository extends JpaRepository<SystemParams, UUID> {
}
