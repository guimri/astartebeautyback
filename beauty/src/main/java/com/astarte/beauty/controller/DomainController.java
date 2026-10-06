package com.astarte.beauty.controller;

import com.astarte.beauty.dto.domain.FornecedorResponse;
import com.astarte.beauty.dto.domain.GrupoPrecificacaoResponse;
import com.astarte.beauty.repository.FornecedorRepository;
import com.astarte.beauty.repository.GrupoPrecificacaoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/* Tabelas de domínio carregadas pelo DomainDataLoader (RNF0013), usadas no
   cadastro de produto e na entrada em estoque. */
@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class DomainController {

    private final GrupoPrecificacaoRepository grupoRepository;
    private final FornecedorRepository fornecedorRepository;

    @GetMapping("/grupos-precificacao")
    public ResponseEntity<List<GrupoPrecificacaoResponse>> gruposPrecificacao() {
        return ResponseEntity.ok(grupoRepository.findAll(Sort.by("nome")).stream()
                .map(g -> new GrupoPrecificacaoResponse(g.getId(), g.getNome(), g.getMargem()))
                .toList());
    }

    @GetMapping("/fornecedores")
    public ResponseEntity<List<FornecedorResponse>> fornecedores() {
        return ResponseEntity.ok(fornecedorRepository.findAll(Sort.by("nome")).stream()
                .map(f -> new FornecedorResponse(f.getId(), f.getNome()))
                .toList());
    }
}
