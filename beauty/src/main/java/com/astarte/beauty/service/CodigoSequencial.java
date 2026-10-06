package com.astarte.beauty.service;

import java.util.Optional;

/* RNF0021/RNF0035 - código único sequencial no formato PREFIXO-00000.
   Parte do maior código já existente (e não do count()), para não repetir
   códigos quando algum registro é excluído. */
final class CodigoSequencial {

    private CodigoSequencial() {
    }

    static String proximo(String prefixo, Optional<String> maiorExistente) {
        long ultimo = maiorExistente
                .map(codigo -> codigo.substring(prefixo.length() + 1))
                .map(Long::parseLong)
                .orElse(0L);
        return prefixo + "-" + String.format("%05d", ultimo + 1);
    }
}
