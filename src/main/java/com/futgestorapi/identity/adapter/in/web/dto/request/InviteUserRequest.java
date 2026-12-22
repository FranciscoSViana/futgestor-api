package com.futgestorapi.identity.adapter.in.web.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record InviteUserRequest(
        @NotBlank(message = "Informe o e-mail.")
        @Size(max = 254, message = "E-mail muito longo.")
        @Pattern(regexp = "^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$", message = "E-mail inválido.")
        String email,

        @NotBlank(message = "Informe o nome.")
        @Size(max = 120, message = "Nome muito longo.")
        String fullName,

        @NotBlank(message = "Informe o papel.")
        @Pattern(regexp = "MANAGER|MEMBER", message = "Papel inválido.")
        String role,

        UUID memberId) { // NOVO: opcional
}
