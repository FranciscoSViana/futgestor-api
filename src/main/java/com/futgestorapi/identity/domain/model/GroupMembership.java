package com.futgestorapi.identity.domain.model;


import com.futgestorapi.shared.domain.model.GroupId;

import java.util.Objects;

/**
 * Vínculo de uma conta com um grupo e o papel que ela exerce nele.
 */
public record GroupMembership(UserId userId, GroupId groupId, GroupRole role, boolean active) {

    public GroupMembership {
        Objects.requireNonNull(userId, "userId must not be null");
        Objects.requireNonNull(groupId, "groupId must not be null");
        Objects.requireNonNull(role, "role must not be null");
    }

    public boolean belongsTo(GroupId other) {
        return groupId.equals(other);
    }

    /**
     * Só um vínculo ativo de gestor administra o grupo.
     */
    public boolean canManageGroup() {
        return active && role == GroupRole.MANAGER;
    }

    public GroupMembership withRole(GroupRole newRole) { // NOVO
        return new GroupMembership(userId, groupId, newRole, active); // NOVO
    } // NOVO

    public GroupMembership deactivate() {
        return new GroupMembership(userId, groupId, role, false);
    }
}
