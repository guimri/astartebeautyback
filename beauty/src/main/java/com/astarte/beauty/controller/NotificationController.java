package com.astarte.beauty.controller;

import com.astarte.beauty.dto.notification.NotificationResponse;
import com.astarte.beauty.service.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/clientes/{clienteId}/notificacoes")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationService notificationService;

    @GetMapping
    public ResponseEntity<List<NotificationResponse>> listar(@PathVariable UUID clienteId) {
        return ResponseEntity.ok(notificationService.listar(clienteId));
    }

    @PatchMapping("/lidas")
    public ResponseEntity<Void> marcarComoLidas(@PathVariable UUID clienteId) {
        notificationService.marcarTodasComoLidas(clienteId);
        return ResponseEntity.noContent().build();
    }
}
