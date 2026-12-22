package com.futgestorapi.identity.application.service;

import com.futgestorapi.identity.application.command.InviteUserCommand;
import com.futgestorapi.identity.application.port.in.InviteUserUseCase;
import com.futgestorapi.identity.application.port.out.LoadMembershipPort;
import com.futgestorapi.identity.application.port.out.SaveInvitationPort;
import com.futgestorapi.identity.application.port.out.TokenGeneratorPort;
import com.futgestorapi.identity.application.result.InvitationIssuedResult;
import com.futgestorapi.identity.domain.exception.MemberAlreadyInGroupException;
import com.futgestorapi.identity.domain.exception.NotGroupManagerException;
import com.futgestorapi.identity.domain.model.GroupMembership;
import com.futgestorapi.identity.domain.model.Invitation;
import com.futgestorapi.identity.domain.model.InvitationId;
import com.futgestorapi.shared.tenant.MemberAccountLinker;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;

@Service
@Transactional
public class InviteUserService implements InviteUserUseCase {

    private final LoadMembershipPort loadMembershipPort;
    private final SaveInvitationPort saveInvitationPort;
    private final TokenGeneratorPort tokenGeneratorPort;
    private final MemberAccountLinker memberAccountLinker; // NOVO
    private final Clock clock;
    private final Duration validity;

    public InviteUserService(
            LoadMembershipPort loadMembershipPort,
            SaveInvitationPort saveInvitationPort,
            TokenGeneratorPort tokenGeneratorPort,
            MemberAccountLinker memberAccountLinker, // NOVO
            Clock clock,
            @Value("${futgestor.invitation.validity:7d}") Duration validity) {
        this.loadMembershipPort = loadMembershipPort;
        this.saveInvitationPort = saveInvitationPort;
        this.tokenGeneratorPort = tokenGeneratorPort;
        this.memberAccountLinker = memberAccountLinker; // NOVO
        this.clock = clock;
        this.validity = validity;
    }

    @Override
    public InvitationIssuedResult execute(InviteUserCommand command) {
        loadMembershipPort.find(command.invitedBy(), command.groupId())
                .filter(GroupMembership::canManageGroup)
                .orElseThrow(NotGroupManagerException::new);
        if (loadMembershipPort.existsActiveMemberWithEmail(command.groupId(), command.email())) {
            throw new MemberAlreadyInGroupException();
        }
        if (command.memberId() != null) { // NOVO: só depois de provar que quem convida é gestor
            memberAccountLinker.requireLinkable(command.groupId(), command.memberId());
        }

        String token = tokenGeneratorPort.newToken();
        Invitation invitation = Invitation.issue(
                InvitationId.newId(),
                command.groupId(),
                command.email(),
                command.fullName(),
                command.role(),
                tokenGeneratorPort.hash(token),
                command.invitedBy(),
                clock.instant(),
                validity,
                command.memberId()); // NOVO
        saveInvitationPort.save(invitation);
        return new InvitationIssuedResult(invitation.id(), token, invitation.expiresAt());
    }
}
