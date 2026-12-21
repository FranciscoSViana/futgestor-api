package com.futgestorapi.shared.config;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class SchedulerSecretVerifierTest {

    private static final String SECRET = "segredo-somente-de-teste";

    @Test
    void acceptsOnlyTheConfiguredSecret() {
        SchedulerSecretVerifier verifier = new SchedulerSecretVerifier(SECRET);

        assertThat(verifier.isValid(SECRET)).isTrue();
        assertThat(verifier.isValid("outro")).isFalse();
        assertThat(verifier.isValid("")).isFalse();
        assertThat(verifier.isValid(null)).isFalse();
    }

    @Test
    void withoutConfiguredSecretEverythingIsRejected() {
        assertThat(new SchedulerSecretVerifier("").isValid("")).isFalse();
        assertThat(new SchedulerSecretVerifier("").isValid("qualquer")).isFalse();
        assertThat(new SchedulerSecretVerifier("   ").isValid("   ")).isFalse();
        assertThat(new SchedulerSecretVerifier(null).isValid(null)).isFalse();
    }
}
