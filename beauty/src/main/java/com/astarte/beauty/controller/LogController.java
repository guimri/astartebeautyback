package com.astarte.beauty.controller;

import com.astarte.beauty.dto.log.LogEntryResponse;
import com.astarte.beauty.service.LogService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequiredArgsConstructor
public class LogController {

    private final LogService logService;

    /* RNF0012 - consulta dos registros de escrita (somente leitura) */
    @GetMapping("/api/admin/logs")
    public ResponseEntity<List<LogEntryResponse>> listar(
            @RequestParam(required = false) String entidade,
            @RequestParam(required = false) String usuario
    ) {
        return ResponseEntity.ok(logService.listar(entidade, usuario));
    }
}
