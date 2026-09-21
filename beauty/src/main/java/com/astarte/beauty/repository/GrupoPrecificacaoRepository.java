package com.astarte.beauty.repository;

import com.astarte.beauty.model.GrupoPrecificacao;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface GrupoPrecificacaoRepository extends JpaRepository<GrupoPrecificacao, UUID> {
}
