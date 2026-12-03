package com.astarte.beauty.model.enums;

/* RF0038-RF0040, RN0038-RN0042 - ciclo de vida do pedido.
   Obs.: a interface e o DRS usam o nome com espaço ("EM PROCESSAMENTO"); aqui
   usamos underscore por restrição da linguagem. O frontend faz a conversão ao
   ler a resposta (toOrderStatus, em ordersApi.ts). */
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