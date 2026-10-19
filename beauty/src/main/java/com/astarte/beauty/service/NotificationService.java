package com.astarte.beauty.service;

import com.astarte.beauty.dto.notification.NotificationResponse;
import com.astarte.beauty.model.Customer;
import com.astarte.beauty.model.Notification;
import com.astarte.beauty.repository.NotificationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/* Notificações ao cliente: RN0032 (estoque alterado), RN0044 (bloqueio do
   carrinho), RN0046 (troca autorizada) e mudanças de status da compra. */
@Service
@RequiredArgsConstructor
public class NotificationService {

    private final NotificationRepository repository;

    @Transactional
    public void notificar(Customer customer, String titulo, String mensagem) {
        repository.save(new Notification(null, customer, titulo, mensagem, LocalDateTime.now(), false));
    }

    @Transactional(readOnly = true)
    public List<NotificationResponse> listar(UUID clienteId) {
        return repository.findByCustomerIdOrderByDataDesc(clienteId).stream()
                .map(n -> new NotificationResponse(n.getId(), n.getTitulo(), n.getMensagem(), n.getData(), n.isLida()))
                .toList();
    }

    @Transactional
    public void marcarTodasComoLidas(UUID clienteId) {
        List<Notification> naoLidas = repository.findByCustomerIdAndLidaFalse(clienteId);
        naoLidas.forEach(n -> n.setLida(true));
        repository.saveAll(naoLidas);
    }
}
