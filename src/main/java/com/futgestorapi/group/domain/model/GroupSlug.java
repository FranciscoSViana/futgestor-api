package com.futgestorapi.group.domain.model;

import java.text.Normalizer;
import java.util.Locale;
import java.util.Set;

/**
 * Gera o slug (parte do endereço do grupo) a partir do nome: sem acento, minúsculas, letras e números separados por hífen.
 */
public final class GroupSlug {

    public static final int MAX_BASE_LENGTH = 50;
    private static final String FALLBACK = "grupo";
    private static final Set<String> RESERVED = Set.of(
            "api", "g", "admin", "login", "entrar", "cadastro", "termos", "privacidade", "redefinir-senha",
            "esqueci-senha", "assets", "static", "app", "www", "ajuda", "suporte");

    private GroupSlug() {
    }

    public static String from(String name) {
        String ascii = Normalizer.normalize(name == null ? "" : name, Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "")
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("^-+|-+$", "");
        if (ascii.length() > MAX_BASE_LENGTH) {
            ascii = ascii.substring(0, MAX_BASE_LENGTH).replaceAll("-+$", "");
        }
        if (ascii.isEmpty()) {
            return FALLBACK;
        }
        return RESERVED.contains(ascii) ? ascii + "-" + FALLBACK : ascii;
    }
}
