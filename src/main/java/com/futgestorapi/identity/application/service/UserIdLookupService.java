package com.futgestorapi.identity.application.service;

import com.futgestorapi.identity.application.port.out.LoadUserPort;
import com.futgestorapi.identity.domain.model.Email;
import com.futgestorapi.shared.tenant.UserIdLookup;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class UserIdLookupService implements UserIdLookup {

    private final LoadUserPort loadUserPort;

    public UserIdLookupService(LoadUserPort loadUserPort) {
        this.loadUserPort = loadUserPort;
    }

    @Override
    public Optional<UUID> findUserId(String username) {
        return loadUserPort.findByEmail(new Email(username)).map(user -> user.id().value());
    }
}
