package com.futgestorapi.identity.adapter.out.persistence.entity;

import com.futgestorapi.identity.domain.model.GroupRole;
import jakarta.persistence.*;

import java.util.UUID;

@Entity
@Table(name = "group_membership")
public class GroupMembershipJpaEntity {

    @Id
    private UUID id;

    @Column(name = "user_id", nullable = false, updatable = false)
    private UUID userId;

    @Column(name = "group_id", nullable = false, updatable = false)
    private UUID groupId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private GroupRole role;

    @Column(nullable = false)
    private boolean active;

    protected GroupMembershipJpaEntity() {
        // exigido pelo JPA
    }

    public GroupMembershipJpaEntity(UUID id, UUID userId, UUID groupId, GroupRole role, boolean active) {
        this.id = id;
        this.userId = userId;
        this.groupId = groupId;
        this.role = role;
        this.active = active;
    }

    public void update(GroupRole newRole, boolean newActive) {
        this.role = newRole;
        this.active = newActive;
    }

    public UUID getId() {
        return id;
    }

    public UUID getUserId() {
        return userId;
    }

    public UUID getGroupId() {
        return groupId;
    }

    public GroupRole getRole() {
        return role;
    }

    public boolean isActive() {
        return active;
    }
}
