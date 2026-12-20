package com.futgestorapi.shared.tenant;

import com.futgestorapi.shared.domain.model.GroupId;

import java.util.Objects;
import java.util.Optional;

/**
 * Grupo (tenant) da requisição em andamento. Será preenchido por um filtro de segurança na B1,
 * a partir do vínculo da pessoa autenticada, e nunca apenas do que o navegador envia.
 */
public final class TenantContext {

    private static final ThreadLocal<GroupId> CURRENT = new ThreadLocal<>();

    private TenantContext() {
    }

    public static void set(GroupId groupId) {
        CURRENT.set(Objects.requireNonNull(groupId, "groupId must not be null"));
    }

    public static Optional<GroupId> current() {
        return Optional.ofNullable(CURRENT.get());
    }

    public static GroupId require() {
        return current().orElseThrow(
                () -> new IllegalStateException("No group (tenant) bound to the current request"));
    }

    public static void clear() {
        CURRENT.remove();
    }
}
