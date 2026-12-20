package com.futgestorapi.shared.tenant;

import com.futgestorapi.shared.domain.model.GroupId;

import java.util.Objects;

/**
 * Decisão sobre o acesso de uma pessoa autenticada a um grupo (tenant).
 */
public record TenantAccess(Status status, GroupId groupId) {

    public enum Status {
        GRANTED,
        GROUP_NOT_FOUND,
        NOT_A_MEMBER
    }

    public TenantAccess {
        Objects.requireNonNull(status, "status must not be null");
        if ((status == Status.GRANTED) != (groupId != null)) {
            throw new IllegalArgumentException("groupId deve existir se, e somente se, o acesso foi concedido");
        }
    }

    public static TenantAccess granted(GroupId groupId) {
        return new TenantAccess(Status.GRANTED, groupId);
    }

    public static TenantAccess groupNotFound() {
        return new TenantAccess(Status.GROUP_NOT_FOUND, null);
    }

    public static TenantAccess notAMember() {
        return new TenantAccess(Status.NOT_A_MEMBER, null);
    }
}
