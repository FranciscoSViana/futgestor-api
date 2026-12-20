package com.futgestorapi.identity.adapter.in.web.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record LoginRequest(
        @NotBlank(message = "Informe o e-mail.")
        @Size(max = 254, message = "E-mail inválido.")
        String email,

        @NotBlank(message = "Informe a senha.")
        @Size(max = 128, message = "Senha muito longa.")
        String password) {

    @Override
    public String toString() {
        return "LoginRequest[email=" + email + ", password=***]";
    }
}
