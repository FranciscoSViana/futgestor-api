package com.futgestorapi.identity.application.service;

import com.futgestorapi.identity.application.command.AcceptInvitationCommand;
import com.futgestorapi.identity.application.port.in.AcceptInvitationUseCase;
import com.futgestorapi.identity.application.port.out.*;
import com.futgestorapi.identity.application.result.AcceptInvitationResult;
import com.futgestorapi.identity.domain.exception.EmailAlreadyRegisteredException;
import com.futgestorapi.identity.domain.exception.InvitationNotFoundException;
import com.futgestorapi.identity.domain.model.*;
import com.futgestorapi.shared.tenant.MemberAccountLinker;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;

@Service
@Transactional
public class AcceptInvitationService implements AcceptInvitationUseCase {

    private final LoadInvitationPort loadInvitationPort;
    private final SaveInvitationPort saveInvitationPort;
    private final LoadUserPort loadUserPort;
    private final SaveUserPort saveUserPort;
    private final SaveMembershipPort saveMembershipPort;
    private final PasswordHasherPort passwordHasherPort;
    private final TokenGeneratorPort tokenGeneratorPort;
    private final MemberAccountLinker memberAccountLinker; // NOVO
    private final Clock clock;

    public AcceptInvitationService(
            LoadInvitationPort loadInvitationPort,
            SaveInvitationPort saveInvitationPort,
            LoadUserPort loadUserPort,
            SaveUserPort saveUserPort,
            SaveMembershipPort saveMembershipPort,
            PasswordHasherPort passwordHasherPort,
            TokenGeneratorPort tokenGeneratorPort,
            MemberAccountLinker memberAccountLinker, // NOVO
            Clock clock) {
        this.loadInvitationPort = loadInvitationPort;
        this.saveInvitationPort = saveInvitationPort;
        this.loadUserPort = loadUserPort;
        this.saveUserPort = saveUserPort;
        this.saveMembershipPort = saveMembershipPort;
        this.passwordHasherPort = passwordHasherPort;
        this.tokenGeneratorPort = tokenGeneratorPort;
        this.memberAccountLinker = memberAccountLinker; // NOVO
        this.clock = clock;
    }

    @Override
    public AcceptInvitationResult execute(AcceptInvitationCommand command) {
        PasswordPolicy.validate(command.rawPassword());

        Invitation invitation = loadInvitationPort
                .findByTokenHash(tokenGeneratorPort.hash(command.token()))
                .orElseThrow(InvitationNotFoundException::new);
        Invitation accepted = invitation.accept(clock.instant());

        if (loadUserPort.findByEmail(invitation.email()).isPresent()) {
            throw new EmailAlreadyRegisteredException();
        }

        UserAccount account = UserAccount
                .invite(UserId.newId(), invitation.email(), invitation.fullName())
                .activate(passwordHasherPort.hash(command.rawPassword()));
        saveUserPort.save(account);
        saveMembershipPort.save(new GroupMembership(account.id(), invitation.groupId(), invitation.role(), true));
        if (invitation.memberId() != null) { // NOVO: falhou aqui, a transação inteira é desfeita
            memberAccountLinker.link(invitation.groupId(), invitation.memberId(), account.id().value());
        }
        saveInvitationPort.save(accepted);

        return new AcceptInvitationResult(account.id(), invitation.groupId(), invitation.role());
    }
}
