package com.futgestorapi.identity.domain.model;

import com.futgestorapi.identity.domain.exception.WeakPasswordException;

import java.nio.charset.StandardCharsets;

/**
 * Política de senha: de 10 a 72 caracteres (72 bytes é o limite do BCrypt).
 */
public final class PasswordPolicy {

    public static final int MIN_LENGTH = 10;
    public static final int MAX_BYTES = 72;

    private PasswordPolicy() {
    }

    public static void validate(String rawPassword) {
        if (rawPassword == null || rawPassword.isBlank() || rawPassword.length() < MIN_LENGTH) {
            throw new WeakPasswordException();
        }
        if (rawPassword.getBytes(StandardCharsets.UTF_8).length > MAX_BYTES) {
            throw new WeakPasswordException();
        }
    }
}
