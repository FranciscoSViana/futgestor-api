package com.futgestorapi.identity.adapter.out.persistence;

import com.futgestorapi.identity.adapter.out.persistence.mapper.PasswordResetPersistenceMapper;
import com.futgestorapi.identity.adapter.out.persistence.repository.PasswordResetTokenJpaRepository;
import com.futgestorapi.identity.application.port.out.LoadPasswordResetTokenPort;
import com.futgestorapi.identity.application.port.out.PurgePasswordResetTokensPort; // NOVO
import com.futgestorapi.identity.application.port.out.SavePasswordResetTokenPort;
import com.futgestorapi.identity.domain.model.PasswordResetToken;
import com.futgestorapi.identity.domain.model.UserId;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Optional;

@Component
class PasswordResetPersistenceAdapter implements LoadPasswordResetTokenPort, SavePasswordResetTokenPort, PurgePasswordResetTokensPort { // NOVO

    private final PasswordResetTokenJpaRepository repository;

    PasswordResetPersistenceAdapter(PasswordResetTokenJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    public Optional<PasswordResetToken> findByTokenHash(String tokenHash) {
        return repository.findByTokenHash(tokenHash).map(PasswordResetPersistenceMapper::toToken);
    }

    @Override
    public PasswordResetToken save(PasswordResetToken token) {
        return PasswordResetPersistenceMapper.toToken(
                repository.save(PasswordResetPersistenceMapper.toEntity(token)));
    }

    @Override
    public void invalidatePendingOf(UserId userId, Instant now) {
        repository.invalidatePending(userId.value(), now);
    }

    // NOVO
    @Override
    public int deleteExpiredBefore(Instant cutoff) {
        return repository.deleteExpiredBefore(cutoff);
    }
}
