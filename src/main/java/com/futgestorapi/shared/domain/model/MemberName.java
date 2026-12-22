package com.futgestorapi.shared.domain.model;

import java.util.Objects;
import java.util.UUID;

/**
 * Identificação mínima de um membro (id e nome), para quem precisa listar pessoas sem conhecer o cadastro.
 */
public record MemberName(UUID memberId, String fullName) {

    public MemberName {
        Objects.requireNonNull(memberId, "memberId");
        Objects.requireNonNull(fullName, "fullName");
    }
}
