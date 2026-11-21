package com.astarte.beauty.repository;

import com.astarte.beauty.model.ModeloRecomendacao;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ModeloRecomendacaoRepository extends JpaRepository<ModeloRecomendacao, UUID> {
    Optional<ModeloRecomendacao> findTopByOrderByVersaoDesc();
    List<ModeloRecomendacao> findTop20ByOrderByVersaoDesc();
}
