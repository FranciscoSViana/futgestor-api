package com.futgestorapi.identity.adapter.in.web.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record ChangeMemberRoleRequest(
        @NotBlank(message = "Informe o papel.")
        @Pattern(regexp = "MANAGER|MEMBER", message = "Papel inválido.")
        String role) {
}
