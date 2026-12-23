package com.futgestorapi.identity.application.command;

import com.futgestorapi.identity.domain.model.Email;
import com.futgestorapi.identity.domain.model.RecoveryChannel;

import java.util.Objects;

public record RequestPasswordResetCommand(Email email, RecoveryChannel channel) {

    public RequestPasswordResetCommand {
        Objects.requireNonNull(email, "email must not be null");
        Objects.requireNonNull(channel, "channel must not be null");
    }

    @Override
    public String toString() {
        return "RequestPasswordResetCommand[email=***, channel=" + channel + "]";
    }
}
