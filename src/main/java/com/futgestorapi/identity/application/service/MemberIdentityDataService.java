package com.futgestorapi.identity.application.service;

import com.futgestorapi.identity.application.port.out.AnonymizeInvitationsPort;
import com.futgestorapi.identity.application.port.out.ListInvitationsByMemberPort;
import com.futgestorapi.identity.application.port.out.LoadUserByIdPort;
import com.futgestorapi.identity.domain.model.UserId;
import com.futgestorapi.shared.domain.model.GroupId;
import com.futgestorapi.shared.domain.model.MemberIdentitySnapshot;
import com.futgestorapi.shared.tenant.MemberIdentityData;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/**
 * Entrega ao módulo de membros os dados de identidade de um cadastro (exportação e anonimização LGPD),
 * sem que identidade e membros se conheçam.
 */
@Service
@Transactional
public class MemberIdentityDataService implements MemberIdentityData {

    private final LoadUserByIdPort loadUserPort;
    private final ListInvitationsByMemberPort listInvitationsPort;
    private final AnonymizeInvitationsPort anonymizeInvitationsPort;

    public MemberIdentityDataService(
            LoadUserByIdPort loadUserPort, ListInvitationsByMemberPort listInvitationsPort,
            AnonymizeInvitationsPort anonymizeInvitationsPort) {
        this.loadUserPort = loadUserPort;
        this.listInvitationsPort = listInvitationsPort;
        this.anonymizeInvitationsPort = anonymizeInvitationsPort;
    }

    @Override
    public MemberIdentitySnapshot snapshotOf(GroupId groupId, UUID memberId, UUID linkedUserId) {
        String accountEmail = linkedUserId == null
                ? null
                : loadUserPort.findById(new UserId(linkedUserId)).map(user -> user.email().value()).orElse(null);
        return new MemberIdentitySnapshot(accountEmail, listInvitationsPort.findByMember(groupId, memberId));
    }

    @Override
    public void anonymizeInvitations(GroupId groupId, UUID memberId) {
        anonymizeInvitationsPort.anonymizeByMember(groupId, memberId);
    }
}
