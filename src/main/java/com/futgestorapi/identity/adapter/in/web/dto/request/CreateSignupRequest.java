package com.futgestorapi.identity.adapter.in.web.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CreateSignupRequest(
        @NotBlank(message = "Informe o seu nome.")
        @Size(min = 3, max = 120, message = "O nome deve ter entre 3 e 120 caracteres.")
        String fullName,

        @NotBlank(message = "Informe o e-mail.")
        @Size(max = 254, message = "E-mail muito longo.")
        @Pattern(regexp = "^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$", message = "E-mail inválido.")
        String email,

        @NotBlank(message = "Informe a senha.")
        @Size(max = 128, message = "Senha muito longa.")
        String password,

        @NotBlank(message = "Informe o nome do grupo.")
        @Size(min = 3, max = 120, message = "O nome do grupo deve ter entre 3 e 120 caracteres.")
        String groupName,

        Boolean acceptedTerms) {

    /**
     * Nunca imprime a senha em logs.
     */
    @Override
    public String toString() {
        return "CreateSignupRequest[email=***, password=***]";
    }
}
