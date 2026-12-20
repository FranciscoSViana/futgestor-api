package com.futgestorapi.identity.application.service;

import com.futgestorapi.identity.application.port.in.GetCurrentUserUseCase;
import com.futgestorapi.identity.application.port.out.LoadUserMembershipsPort;
import com.futgestorapi.identity.application.port.out.LoadUserPort;
import com.futgestorapi.identity.application.result.CurrentUserResult;
import com.futgestorapi.identity.domain.model.Email;
import com.futgestorapi.identity.domain.model.GroupMembership;
import com.futgestorapi.identity.domain.model.UserAccount;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class GetCurrentUserService implements GetCurrentUserUseCase {

    private final LoadUserPort loadUserPort;
    private final LoadUserMembershipsPort loadUserMembershipsPort;

    public GetCurrentUserService(LoadUserPort loadUserPort, LoadUserMembershipsPort loadUserMembershipsPort) {
        this.loadUserPort = loadUserPort;
        this.loadUserMembershipsPort = loadUserMembershipsPort;
    }

    @Override
    public CurrentUserResult execute(Email email) {
        UserAccount account = loadUserPort.findByEmail(email)
                .orElseThrow(() -> new IllegalStateException("A sessão aponta para uma conta que não existe mais."));
        List<GroupMembership> memberships = loadUserMembershipsPort.findActiveByUser(account.id());
        return new CurrentUserResult(account.id(), account.email(), account.fullName(), memberships);
    }
}
