package com.futgestorapi.shared.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

/**
 * Valida o segredo do agendador. Sem segredo configurado, tudo é recusado (falha fechada).
 * O segredo vem só de configuração externa (variável SCHEDULER_SECRET), nunca de arquivo versionado.
 */
@Component
public class SchedulerSecretVerifier {

    private final byte[] expectedDigest;

    public SchedulerSecretVerifier(@Value("${futgestor.scheduler.secret:${SCHEDULER_SECRET:}}") String secret) {
        this.expectedDigest = (secret == null || secret.isBlank()) ? null : digest(secret);
    }

    public boolean isValid(String provided) {
        if (expectedDigest == null || provided == null || provided.isEmpty()) {
            return false;
        }
        return MessageDigest.isEqual(expectedDigest, digest(provided));
    }

    private static byte[] digest(String value) {
        try {
            return MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException(exception);
        }
    }
}
