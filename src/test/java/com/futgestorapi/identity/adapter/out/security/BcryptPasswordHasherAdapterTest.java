package com.futgestorapi.identity.adapter.out.security;

import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import static org.assertj.core.api.Assertions.assertThat;

class BcryptPasswordHasherAdapterTest {

    private final BcryptPasswordHasherAdapter adapter = new BcryptPasswordHasherAdapter();
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

    @Test
    void hashIsBcryptAndNotThePlainPassword() {
        String hash = adapter.hash("senha-segura-123");

        assertThat(hash).startsWith("$2").isNotEqualTo("senha-segura-123");
    }

    @Test
    void hashMatchesTheOriginalPasswordOnly() {
        String hash = adapter.hash("senha-segura-123");

        assertThat(encoder.matches("senha-segura-123", hash)).isTrue();
        assertThat(encoder.matches("outra-senha-456", hash)).isFalse();
    }

    @Test
    void samePasswordGivesDifferentHashesBecauseOfTheSalt() {
        assertThat(adapter.hash("senha-segura-123")).isNotEqualTo(adapter.hash("senha-segura-123"));
    }
}
