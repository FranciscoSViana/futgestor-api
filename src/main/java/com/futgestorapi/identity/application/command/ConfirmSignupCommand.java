package com.futgestorapi.identity.application.command;

import java.util.Objects;

public record ConfirmSignupCommand(String token) {

    public ConfirmSignupCommand {
        Objects.requireNonNull(token, "token must not be null");
    }

    @Override
    public String toString() {
        return "ConfirmSignupCommand[token=***]";
    }
}
