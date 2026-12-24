package com.futgestorapi.identity.adapter.out.persistence.mapper;

import com.futgestorapi.identity.adapter.out.persistence.entity.PasswordResetTokenJpaEntity;
import com.futgestorapi.identity.domain.model.PasswordResetToken;
import com.futgestorapi.identity.domain.model.UserId;

public final class PasswordResetPersistenceMapper {

    private PasswordResetPersistenceMapper() {
    }

    public static PasswordResetToken toToken(PasswordResetTokenJpaEntity entity) {
        return new PasswordResetToken(
                entity.getId(),
                new UserId(entity.getUserId()),
                entity.getTokenHash(),
                entity.getChannel(),
                entity.getRequestedBy() == null ? null : new UserId(entity.getRequestedBy()),
                entity.getCreatedAt(),
                entity.getExpiresAt(),
                entity.getUsedAt());
    }

    public static PasswordResetTokenJpaEntity toEntity(PasswordResetToken token) {
        return new PasswordResetTokenJpaEntity(
                token.id(),
                token.userId().value(),
                token.tokenHash(),
                token.channel(),
                token.requestedBy() == null ? null : token.requestedBy().value(),
                token.createdAt(),
                token.expiresAt(),
                token.usedAt());
    }
}
