package com.futgestorapi.identity.support;

import com.futgestorapi.identity.application.port.out.LoadPasswordResetTokenPort;
import com.futgestorapi.identity.application.port.out.LoadUserByIdPort;
import com.futgestorapi.identity.application.port.out.LoadUserMembershipsPort;
import com.futgestorapi.identity.application.port.out.SavePasswordResetTokenPort;
import com.futgestorapi.identity.domain.model.GroupMembership;
import com.futgestorapi.identity.domain.model.PasswordResetToken;
import com.futgestorapi.identity.domain.model.UserAccount;
import com.futgestorapi.identity.domain.model.UserId;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * "Banco" em memória das portas da recuperação de senha; usuários e vínculos vêm do FakeIdentityStore.
 */
public final class FakeRecoveryStore implements
        LoadPasswordResetTokenPort, SavePasswordResetTokenPort, LoadUserByIdPort, LoadUserMembershipsPort {

    public final Map<UUID, PasswordResetToken> tokens = new LinkedHashMap<>();
    private final FakeIdentityStore identity;

    public FakeRecoveryStore(FakeIdentityStore identity) {
        this.identity = identity;
    }

    @Override
    public Optional<PasswordResetToken> findByTokenHash(String tokenHash) {
        return tokens.values().stream().filter(t -> t.tokenHash().equals(tokenHash)).findFirst();
    }

    @Override
    public PasswordResetToken save(PasswordResetToken token) {
        tokens.put(token.id(), token);
        return token;
    }

    @Override
    public void invalidatePendingOf(UserId userId, Instant now) {
        tokens.replaceAll((id, t) -> t.userId().equals(userId) && t.usedAt() == null
                ? new PasswordResetToken(t.id(), t.userId(), t.tokenHash(), t.channel(), t.requestedBy(),
                t.createdAt(), t.expiresAt(), now)
                : t);
    }

    @Override
    public Optional<UserAccount> findById(UserId id) {
        return Optional.ofNullable(identity.users.get(id));
    }

    @Override
    public List<GroupMembership> findActiveByUser(UserId userId) {
        return identity.memberships.stream()
                .filter(m -> m.userId().equals(userId) && m.active())
                .toList();
    }
}
