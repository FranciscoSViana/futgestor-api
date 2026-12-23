package com.futgestorapi.member.application.service;

import com.futgestorapi.member.application.port.out.LoadMemberByUserPort;
import com.futgestorapi.shared.domain.model.GroupId;
import com.futgestorapi.shared.tenant.MyMemberLookup;
import com.futgestorapi.shared.tenant.UserIdLookup;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.UUID;

/**
 * Implementa o contrato usado pela cobrança, sem que cobrança e membros se conheçam.
 */
@Service
@Transactional(readOnly = true)
public class MyMemberLookupService implements MyMemberLookup {

    private final UserIdLookup userIdLookup;
    private final LoadMemberByUserPort loadMemberByUserPort;

    public MyMemberLookupService(UserIdLookup userIdLookup, LoadMemberByUserPort loadMemberByUserPort) {
        this.userIdLookup = userIdLookup;
        this.loadMemberByUserPort = loadMemberByUserPort;
    }

    @Override
    public Optional<UUID> findMemberId(GroupId groupId, String username) {
        return userIdLookup.findUserId(username)
                .flatMap(userId -> loadMemberByUserPort.findByGroupAndUser(groupId, userId))
                .map(member -> member.id().value());
    }
}
