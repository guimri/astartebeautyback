package com.astarte.beauty.controller;

import com.astarte.beauty.dto.params.SystemParamsDTO;
import com.astarte.beauty.service.SystemParamsService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/parametros")
@RequiredArgsConstructor
public class SystemParamsController {

    private final SystemParamsService service;

    @GetMapping
    public ResponseEntity<SystemParamsDTO> consultar() {
        return ResponseEntity.ok(service.consultar());
    }

    @PutMapping
    public ResponseEntity<SystemParamsDTO> alterar(@Valid @RequestBody SystemParamsDTO dto) {
        return ResponseEntity.ok(service.alterar(dto));
    }
}
