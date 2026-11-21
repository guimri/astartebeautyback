package com.astarte.beauty.repository;

import com.astarte.beauty.model.ChatInteracao;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.UUID;

public interface ChatInteracaoRepository extends JpaRepository<ChatInteracao, UUID> {

    List<ChatInteracao> findByCustomerId(UUID customerId);

    @Query("select i from ChatInteracao i join fetch i.customer where i.util is not null order by i.dataAvaliacao desc")
    List<ChatInteracao> avaliadas(Pageable pagina);
}
