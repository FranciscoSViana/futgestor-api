package com.futgestorapi.identity.adapter.out.persistence;

import com.futgestorapi.identity.adapter.out.persistence.mapper.IdentityPersistenceMapper;
import com.futgestorapi.identity.adapter.out.persistence.repository.UserAccountJpaRepository;
import com.futgestorapi.identity.application.port.out.LoadUserByIdPort;
import com.futgestorapi.identity.domain.model.UserAccount;
import com.futgestorapi.identity.domain.model.UserId;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
class UserLookupPersistenceAdapter implements LoadUserByIdPort {

    private final UserAccountJpaRepository repository;

    UserLookupPersistenceAdapter(UserAccountJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    public Optional<UserAccount> findById(UserId id) {
        return repository.findById(id.value()).map(IdentityPersistenceMapper::toUser);
    }
}
