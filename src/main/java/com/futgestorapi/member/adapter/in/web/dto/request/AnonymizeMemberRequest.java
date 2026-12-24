package com.futgestorapi.member.adapter.in.web.dto.request;

import jakarta.validation.constraints.NotBlank;

public record AnonymizeMemberRequest(@NotBlank(message = "Digite o nome do membro para confirmar.") String confirmName) {
}
