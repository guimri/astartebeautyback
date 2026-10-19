package com.astarte.beauty.service;

import com.astarte.beauty.repository.CartItemRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.UUID;

/* RN0044 / RN0045 - verificação periódica dos carrinhos: libera para outros
   clientes os itens cujo bloqueio expirou e envia o aviso antes da expiração,
   mesmo que o dono do carrinho não volte a acessá-lo. */
@Slf4j
@Component
@RequiredArgsConstructor
public class ExpiracaoCarrinhos {

    private final CartItemRepository cartItemRepository;
    private final CartService cartService;

    @Scheduled(fixedDelayString = "${astarte.carrinho.intervalo-expiracao-ms:30000}", initialDelay = 15000)
    public void verificar() {
        for (UUID clienteId : cartItemRepository.findDistinctCustomerIds()) {
            try {
                cartService.processarExpiracao(clienteId);
            } catch (Exception e) {
                log.warn("Falha ao verificar a expiração do carrinho do cliente {}: {}", clienteId, e.getMessage());
            }
        }
    }
}
