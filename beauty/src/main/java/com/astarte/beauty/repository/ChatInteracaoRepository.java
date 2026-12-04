package com.astarte.beauty.repository;

import com.astarte.beauty.model.ChatInteracao;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ChatInteracaoRepository extends JpaRepository<ChatInteracao, UUID> {

    List<ChatInteracao> findByCustomerId(UUID customerId);
}
