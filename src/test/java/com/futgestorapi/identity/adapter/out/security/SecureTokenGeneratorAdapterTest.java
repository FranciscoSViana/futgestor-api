package com.futgestorapi.identity.adapter.out.security;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class SecureTokenGeneratorAdapterTest {

    private final SecureTokenGeneratorAdapter adapter = new SecureTokenGeneratorAdapter();

    @Test
    void generatesUrlSafeTokensOf43Characters() {
        assertThat(adapter.newToken()).matches("[A-Za-z0-9_-]{43}");
    }

    @Test
    void neverRepeatsATokenAcrossAThousandDraws() {
        Set<String> tokens = IntStream.range(0, 1000)
                .mapToObj(i -> adapter.newToken())
                .collect(Collectors.toSet());

        assertThat(tokens).hasSize(1000);
    }

    @Test
    void hashIsTheStandardSha256InHex() {
        assertThat(adapter.hash("abc"))
                .isEqualTo("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad");
    }

    @Test
    void differentTokensHaveDifferentHashesAndHashIsNeverTheToken() {
        String token = adapter.newToken();

        assertThat(adapter.hash(token)).hasSize(64).isNotEqualTo(token);
        assertThat(adapter.hash(token)).isNotEqualTo(adapter.hash(adapter.newToken()));
    }
}
