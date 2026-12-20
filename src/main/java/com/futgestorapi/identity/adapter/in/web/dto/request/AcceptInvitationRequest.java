package com.futgestorapi.identity.adapter.in.web.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AcceptInvitationRequest(
        @NotBlank(message = "Informe o token do convite.")
        @Size(max = 100, message = "Token inválido.")
        String token,

        @NotBlank(message = "Informe a senha.")
        @Size(max = 128, message = "Senha muito longa.")
        String password) {

    /**
     * Nunca imprime a senha nem o token em logs.
     */
    @Override
    public String toString() {
        return "AcceptInvitationRequest[token=***, password=***]";
    }
}
