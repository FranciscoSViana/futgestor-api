package com.futgestorapi.identity.adapter.in.web.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ConfirmSignupRequest(
        @NotBlank(message = "Informe o token do link.")
        @Size(max = 100, message = "Token inválido.")
        String token) {

    @Override
    public String toString() {
        return "ConfirmSignupRequest[token=***]";
    }
}
