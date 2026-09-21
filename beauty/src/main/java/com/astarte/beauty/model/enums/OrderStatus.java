package com.astarte.beauty.model.enums;

/* RF0038-RF0040, RN0038-RN0042 - ciclo de vida do pedido.
   Obs.: o frontend usa strings com espaço ("EM PROCESSAMENTO"); aqui usamos
   underscore por restrição da linguagem. Isso será tratado na serialização
   quando integrarmos os dois lados. */
public enum OrderStatus {
    EM_PROCESSAMENTO,
    APROVADA,
    REPROVADA,
    EM_TRANSPORTE,
    ENTREGUE,
    EM_TROCA,
    TROCA_AUTORIZADA,
    TROCADO,
    CANCELADA
}