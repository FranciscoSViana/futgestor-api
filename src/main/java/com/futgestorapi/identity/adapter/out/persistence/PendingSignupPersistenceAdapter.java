package com.futgestorapi.identity.adapter.out.persistence;

import com.futgestorapi.identity.adapter.out.persistence.mapper.PendingSignupPersistenceMapper;
import com.futgestorapi.identity.adapter.out.persistence.repository.PendingSignupJpaRepository;
import com.futgestorapi.identity.application.port.out.LoadPendingSignupPort;
import com.futgestorapi.identity.application.port.out.PurgePendingSignupsPort;
import com.futgestorapi.identity.application.port.out.SavePendingSignupPort;
import com.futgestorapi.identity.domain.model.Email;
import com.futgestorapi.identity.domain.model.PendingSignup;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Optional;

@Component
class PendingSignupPersistenceAdapter implements LoadPendingSignupPort, SavePendingSignupPort, PurgePendingSignupsPort {

    private final PendingSignupJpaRepository repository;

    PendingSignupPersistenceAdapter(PendingSignupJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    public Optional<PendingSignup> findByTokenHash(String tokenHash) {
        return repository.findByTokenHash(tokenHash).map(PendingSignupPersistenceMapper::toDomain);
    }

    @Override
    public PendingSignup save(PendingSignup signup) {
        return PendingSignupPersistenceMapper.toDomain(repository.save(PendingSignupPersistenceMapper.toEntity(signup)));
    }

    @Override
    public void deleteUnconfirmedOf(Email email) {
        repository.deleteUnconfirmedByEmail(email.value());
    }

    @Override
    public int deleteExpiredBefore(Instant cutoff) {
        return repository.deleteExpiredBefore(cutoff);
    }
}
