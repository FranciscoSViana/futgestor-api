package com.futgestorapi.identity.support;

import com.futgestorapi.identity.application.port.out.PasswordHasherPort;

public final class FakePasswordHasher implements PasswordHasherPort {

    @Override
    public String hash(String rawPassword) {
        return "hashed:" + rawPassword;
    }
}
