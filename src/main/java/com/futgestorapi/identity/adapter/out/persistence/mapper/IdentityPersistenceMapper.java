package com.futgestorapi.identity.adapter.out.persistence.mapper;

import com.futgestorapi.identity.adapter.out.persistence.entity.GroupMembershipJpaEntity;
import com.futgestorapi.identity.adapter.out.persistence.entity.InvitationJpaEntity;
import com.futgestorapi.identity.adapter.out.persistence.entity.UserAccountJpaEntity;
import com.futgestorapi.identity.domain.model.*;
import com.futgestorapi.shared.domain.model.GroupId;

import java.util.UUID;

public final class IdentityPersistenceMapper {

    private IdentityPersistenceMapper() {
    }

    public static UserAccount toUser(UserAccountJpaEntity entity) {
        return new UserAccount(
                new UserId(entity.getId()),
                new Email(entity.getEmail()),
                entity.getFullName(),
                entity.getStatus(),
                entity.getPasswordHash());
    }

    public static UserAccountJpaEntity toUserEntity(UserAccount account) {
        return new UserAccountJpaEntity(
                account.id().value(),
                account.email().value(),
                account.fullName(),
                account.status(),
                account.passwordHash());
    }

    public static GroupMembership toMembership(GroupMembershipJpaEntity entity) {
        return new GroupMembership(
                new UserId(entity.getUserId()),
                new GroupId(entity.getGroupId()),
                entity.getRole(),
                entity.isActive());
    }

    public static GroupMembershipJpaEntity toMembershipEntity(UUID id, GroupMembership membership) {
        return new GroupMembershipJpaEntity(
                id,
                membership.userId().value(),
                membership.groupId().value(),
                membership.role(),
                membership.active());
    }

    public static Invitation toInvitation(InvitationJpaEntity entity) {
        return new Invitation(
                new InvitationId(entity.getId()),
                new GroupId(entity.getGroupId()),
                new Email(entity.getEmail()),
                entity.getFullName(),
                entity.getRole(),
                entity.getTokenHash(),
                entity.getInvitedBy() == null ? null : new UserId(entity.getInvitedBy()),
                entity.getCreatedAt(),
                entity.getExpiresAt(),
                entity.getStatus(),
                entity.getAcceptedAt(),
                entity.getMemberId()); // NOVO
    }

    public static InvitationJpaEntity toInvitationEntity(Invitation invitation) {
        return new InvitationJpaEntity(
                invitation.id().value(),
                invitation.groupId().value(),
                invitation.email().value(),
                invitation.fullName(),
                invitation.role(),
                invitation.tokenHash(),
                invitation.invitedBy() == null ? null : invitation.invitedBy().value(),
                invitation.createdAt(),
                invitation.expiresAt(),
                invitation.status(),
                invitation.acceptedAt(),
                invitation.memberId()); // NOVO
    }
}
