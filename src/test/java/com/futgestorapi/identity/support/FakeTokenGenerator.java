package com.futgestorapi.identity.support;

import com.futgestorapi.identity.application.port.out.TokenGeneratorPort;

import java.util.concurrent.atomic.AtomicInteger;

public final class FakeTokenGenerator implements TokenGeneratorPort {

    private final AtomicInteger counter = new AtomicInteger();

    @Override
    public String newToken() {
        return "token-" + counter.incrementAndGet();
    }

    @Override
    public String hash(String token) {
        return "hash(" + token + ")";
    }
}
