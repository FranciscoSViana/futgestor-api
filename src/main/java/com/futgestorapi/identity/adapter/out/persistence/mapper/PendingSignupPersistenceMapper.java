package com.futgestorapi.identity.adapter.out.persistence.mapper;

import com.futgestorapi.identity.adapter.out.persistence.entity.PendingSignupJpaEntity;
import com.futgestorapi.identity.domain.model.Email;
import com.futgestorapi.identity.domain.model.PendingSignup;

public final class PendingSignupPersistenceMapper {

    private PendingSignupPersistenceMapper() {
    }

    public static PendingSignup toDomain(PendingSignupJpaEntity entity) {
        return new PendingSignup(
                entity.getId(),
                new Email(entity.getEmail()),
                entity.getFullName(),
                entity.getPasswordHash(),
                entity.getGroupName(),
                entity.getTokenHash(),
                entity.getTermsVersion(),
                entity.getTermsAcceptedAt(),
                entity.getIpHash(),
                entity.getCreatedAt(),
                entity.getExpiresAt(),
                entity.getConfirmedAt());
    }

    public static PendingSignupJpaEntity toEntity(PendingSignup signup) {
        return new PendingSignupJpaEntity(
                signup.id(),
                signup.email().value(),
                signup.fullName(),
                signup.passwordHash(),
                signup.groupName(),
                signup.tokenHash(),
                signup.termsVersion(),
                signup.termsAcceptedAt(),
                signup.ipHash(),
                signup.createdAt(),
                signup.expiresAt(),
                signup.confirmedAt());
    }
}
