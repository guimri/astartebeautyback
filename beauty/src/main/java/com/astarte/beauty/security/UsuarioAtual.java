package com.astarte.beauty.security;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

/* E-mail do usuário autenticado na requisição (token JWT), ou "sistema" quando
   a operação não tem usuário (tarefas agendadas, cadastro público). Usado no
   log de transações (RNF0012) e no histórico de status dos pedidos. */
public final class UsuarioAtual {

    private UsuarioAtual() {
    }

    public static String identificacao() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.isAuthenticated() && !"anonymousUser".equals(auth.getPrincipal())) {
            return auth.getName();
        }
        return "sistema";
    }
}
