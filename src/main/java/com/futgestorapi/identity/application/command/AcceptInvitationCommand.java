package com.futgestorapi.identity.application.command;

import java.util.Objects;

public record AcceptInvitationCommand(String token, String rawPassword) {

    public AcceptInvitationCommand {
        Objects.requireNonNull(token, "token must not be null");
        Objects.requireNonNull(rawPassword, "rawPassword must not be null");
    }

    /**
     * Nunca imprime token nem senha em logs.
     */
    @Override
    public String toString() {
        return "AcceptInvitationCommand[token=***, rawPassword=***]";
    }
}
