package com.futgestorapi.identity.adapter.out.persistence;

import com.futgestorapi.identity.adapter.out.persistence.mapper.IdentityPersistenceMapper;
import com.futgestorapi.identity.adapter.out.persistence.repository.InvitationJpaRepository;
import com.futgestorapi.identity.application.port.out.LoadInvitationPort;
import com.futgestorapi.identity.application.port.out.SaveInvitationPort;
import com.futgestorapi.identity.domain.model.Invitation;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
class InvitationPersistenceAdapter implements LoadInvitationPort, SaveInvitationPort {

    private final InvitationJpaRepository repository;

    InvitationPersistenceAdapter(InvitationJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    public Optional<Invitation> findByTokenHash(String tokenHash) {
        return repository.findByTokenHash(tokenHash).map(IdentityPersistenceMapper::toInvitation);
    }

    @Override
    public Invitation save(Invitation invitation) {
        return IdentityPersistenceMapper.toInvitation(
                repository.save(IdentityPersistenceMapper.toInvitationEntity(invitation)));
    }
}
