package com.futgestorapi.identity.support;

import com.futgestorapi.identity.application.port.out.RecoveryDeliveryPort;
import com.futgestorapi.identity.domain.model.Email;
import com.futgestorapi.identity.domain.model.RecoveryChannel;
import com.futgestorapi.identity.domain.model.UserId;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

public final class FakeRecoveryDelivery implements RecoveryDeliveryPort {

    public final List<String> emails = new ArrayList<>();
    public final List<String> links = new ArrayList<>();
    public boolean failing;
    private final RecoveryChannel channel;

    public FakeRecoveryDelivery(RecoveryChannel channel) {
        this.channel = channel;
    }

    @Override
    public RecoveryChannel channel() {
        return channel;
    }

    @Override
    public void deliver(UserId userId, Email email, String fullName, String link, Instant expiresAt) {
        if (failing) {
            throw new IllegalStateException("falha simulada de envio");
        }
        emails.add(email.value());
        links.add(link);
    }
}
