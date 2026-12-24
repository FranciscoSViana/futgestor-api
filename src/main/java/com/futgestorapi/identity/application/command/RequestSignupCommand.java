package com.futgestorapi.identity.application.command;

import com.futgestorapi.identity.domain.model.Email;

import java.util.Objects;

public record RequestSignupCommand(
        String fullName, Email email, String password, String groupName, boolean acceptedTerms, String clientIp) {

    public RequestSignupCommand {
        Objects.requireNonNull(fullName, "fullName must not be null");
        Objects.requireNonNull(email, "email must not be null");
        Objects.requireNonNull(password, "password must not be null");
        Objects.requireNonNull(groupName, "groupName must not be null");
        clientIp = clientIp == null ? "unknown" : clientIp;
    }

    @Override
    public String toString() {
        return "RequestSignupCommand[email=***, password=***, groupName=***, acceptedTerms=" + acceptedTerms + "]";
    }
}
