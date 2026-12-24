package com.futgestorapi.identity.adapter.out.security;

import com.futgestorapi.identity.application.port.out.SessionTerminatorPort;
import com.futgestorapi.identity.domain.model.Email;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.session.FindByIndexNameSessionRepository;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Encerra as sessões do Spring Session (guardadas no PostgreSQL) pelo nome do usuário, que é o e-mail.
 */
@Component
class SpringSessionTerminatorAdapter implements SessionTerminatorPort {

    private final ObjectProvider<FindByIndexNameSessionRepository<?>> repository;

    SpringSessionTerminatorAdapter(ObjectProvider<FindByIndexNameSessionRepository<?>> repository) {
        this.repository = repository;
    }

    @Override
    public void terminateAllOf(Email email) {
        FindByIndexNameSessionRepository<?> sessions = repository.getIfAvailable();
        if (sessions == null) {
            return;
        }
        List<String> ids = List.copyOf(sessions.findByPrincipalName(email.value()).keySet());
        for (String id : ids) {
            sessions.deleteById(id);
        }
    }
}
