package com.astarte.beauty.dto.notification;

import java.time.LocalDateTime;
import java.util.UUID;

public record NotificationResponse(UUID id, String titulo, String mensagem, LocalDateTime data, boolean lida) {
}
