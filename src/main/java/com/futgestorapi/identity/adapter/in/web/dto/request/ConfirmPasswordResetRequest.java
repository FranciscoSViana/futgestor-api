package com.futgestorapi.identity.adapter.in.web.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ConfirmPasswordResetRequest(
        @NotBlank(message = "Informe o token do link.")
        @Size(max = 100, message = "Token inválido.")
        String token,

        @NotBlank(message = "Informe a nova senha.")
        @Size(max = 128, message = "Senha muito longa.")
        String password) {

    /**
     * Nunca imprime a senha nem o token em logs.
     */
    @Override
    public String toString() {
        return "ConfirmPasswordResetRequest[token=***, password=***]";
    }
}
