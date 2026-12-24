package com.futgestorapi.identity.adapter.out.persistence;

import com.futgestorapi.identity.adapter.out.persistence.mapper.IdentityPersistenceMapper;
import com.futgestorapi.identity.adapter.out.persistence.repository.UserAccountJpaRepository;
import com.futgestorapi.identity.application.port.out.LoadUserPort;
import com.futgestorapi.identity.application.port.out.SaveUserPort;
import com.futgestorapi.identity.domain.model.Email;
import com.futgestorapi.identity.domain.model.UserAccount;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
class UserPersistenceAdapter implements LoadUserPort, SaveUserPort {

    private final UserAccountJpaRepository repository;

    UserPersistenceAdapter(UserAccountJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    public Optional<UserAccount> findByEmail(Email email) {
        return repository.findByEmail(email.value()).map(IdentityPersistenceMapper::toUser);
    }

    @Override
    public UserAccount save(UserAccount account) {
        return IdentityPersistenceMapper.toUser(repository.save(IdentityPersistenceMapper.toUserEntity(account)));
    }
}
