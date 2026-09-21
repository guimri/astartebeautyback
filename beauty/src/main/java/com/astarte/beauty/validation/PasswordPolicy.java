package com.astarte.beauty.validation;

import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/* RNF0031 - senha forte: mínimo 8 caracteres, maiúscula, minúscula e caractere especial.
   RNF0032 - confirmação de senha.
   Espelha a mesma regra usada no SecurityModel.ts do frontend. */
@Component
public class PasswordPolicy {

    private static final Pattern MAIUSCULA = Pattern.compile("[A-ZÀ-Ý]");
    private static final Pattern MINUSCULA = Pattern.compile("[a-zà-ý]");
    private static final Pattern ESPECIAL = Pattern.compile("[^A-Za-zÀ-ÿ0-9]");

    public List<String> validarForca(String senha) {
        List<String> erros = new ArrayList<>();

        if (senha == null || senha.length() < 8) {
            erros.add("A senha deve ter pelo menos 8 caracteres.");
        }
        if (senha == null || !MAIUSCULA.matcher(senha).find()) {
            erros.add("A senha deve conter ao menos uma letra maiúscula.");
        }
        if (senha == null || !MINUSCULA.matcher(senha).find()) {
            erros.add("A senha deve conter ao menos uma letra minúscula.");
        }
        if (senha == null || !ESPECIAL.matcher(senha).find()) {
            erros.add("A senha deve conter ao menos um caractere especial.");
        }

        return erros;
    }

    public boolean confirmacaoValida(String senha, String confirmacao) {
        return senha != null && senha.equals(confirmacao);
    }
}