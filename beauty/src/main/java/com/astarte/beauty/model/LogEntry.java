package com.astarte.beauty.model;

import com.astarte.beauty.model.enums.OperacaoLog;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.UUID;

/* RNF0012 - log de toda operação de escrita (inserção/alteração) */
@Entity
@Table(name = "log_entries")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor
public class LogEntry {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private LocalDateTime dataHora;

    @Column(nullable = false)
    private String usuario;

    @Column(nullable = false)
    private String entidade;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private OperacaoLog operacao;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String descricao;

    @Column(columnDefinition = "TEXT")
    private String dados; // snapshot em JSON dos dados alterados
}
