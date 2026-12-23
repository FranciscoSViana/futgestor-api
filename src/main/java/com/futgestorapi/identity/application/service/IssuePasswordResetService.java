package com.futgestorapi.identity.application.service;

import com.futgestorapi.identity.application.command.IssuePasswordResetCommand;
import com.futgestorapi.identity.application.port.in.IssuePasswordResetUseCase;
import com.futgestorapi.identity.application.port.out.LoadMembershipPort;
import com.futgestorapi.identity.application.port.out.LoadUserByIdPort;
import com.futgestorapi.identity.application.port.out.LoadUserMembershipsPort;
import com.futgestorapi.identity.application.port.out.LoadUserPort;
import com.futgestorapi.identity.application.result.PasswordResetIssuedResult;
import com.futgestorapi.identity.domain.exception.ManualRecoveryNotAllowedException;
import com.futgestorapi.identity.domain.exception.MemberWithoutAccountException;
import com.futgestorapi.identity.domain.exception.NotGroupManagerException;
import com.futgestorapi.identity.domain.model.*;
import com.futgestorapi.shared.tenant.MemberAccountLookup;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class IssuePasswordResetService implements IssuePasswordResetUseCase {

    private static final Logger LOG = LoggerFactory.getLogger(IssuePasswordResetService.class);

    private final LoadUserPort loadUserPort;
    private final LoadUserByIdPort loadUserByIdPort;
    private final LoadMembershipPort loadMembershipPort;
    private final LoadUserMembershipsPort loadUserMembershipsPort;
    private final MemberAccountLookup memberAccountLookup;
    private final RecoveryLinkService recoveryLinkService;

    public IssuePasswordResetService(
            LoadUserPort loadUserPort,
            LoadUserByIdPort loadUserByIdPort,
            LoadMembershipPort loadMembershipPort,
            LoadUserMembershipsPort loadUserMembershipsPort,
            MemberAccountLookup memberAccountLookup,
            RecoveryLinkService recoveryLinkService) {
        this.loadUserPort = loadUserPort;
        this.loadUserByIdPort = loadUserByIdPort;
        this.loadMembershipPort = loadMembershipPort;
        this.loadUserMembershipsPort = loadUserMembershipsPort;
        this.memberAccountLookup = memberAccountLookup;
        this.recoveryLinkService = recoveryLinkService;
    }

    @Override
    public PasswordResetIssuedResult execute(IssuePasswordResetCommand command) {
        UserAccount requester = loadUserPort.findByEmail(new Email(command.requesterEmail()))
                .orElseThrow(NotGroupManagerException::new);
        loadMembershipPort.find(requester.id(), command.groupId())
                .filter(GroupMembership::canManageGroup)
                .orElseThrow(NotGroupManagerException::new);

        UserAccount target = memberAccountLookup.findLinkedUserId(command.groupId(), command.memberId())
                .flatMap(userId -> loadUserByIdPort.findById(new UserId(userId)))
                .filter(UserAccount::canLogin)
                .orElseThrow(MemberWithoutAccountException::new);
        GroupMembership targetMembership = loadMembershipPort.find(target.id(), command.groupId())
                .filter(GroupMembership::active)
                .orElseThrow(MemberWithoutAccountException::new);

        if (command.channel() == RecoveryChannel.MANUAL && !canReceiveLinkThroughManager(target, targetMembership)) {
            throw new ManualRecoveryNotAllowedException();
        }

        PasswordResetIssuedResult issued = recoveryLinkService.issue(target, command.channel(), requester.id());
        LOG.info("Link de redefinição emitido: grupo={}, conta={}, canal={}, por={}",
                command.groupId(), target.id(), command.channel(), requester.id());
        if (command.channel() == RecoveryChannel.MANUAL) {
            return issued;
        }
        // O link foi direto à pessoa: nem o gestor que pediu o vê.
        return new PasswordResetIssuedResult(issued.channel(), issued.delivered(), null, issued.expiresAt());
    }

    /**
     * Regra de segurança: com o link nas mãos, o gestor poderia definir a senha e entrar como aquela pessoa. Isso só
     * é aceitável quando a conta é só de um membro comum deste grupo. Se a pessoa também gere ou participa de
     * outro grupo, o link só pode ir direto a ela (e-mail, WhatsApp, Telegram).
     */
    private boolean canReceiveLinkThroughManager(UserAccount target, GroupMembership membershipHere) {
        List<GroupMembership> all = loadUserMembershipsPort.findActiveByUser(target.id());
        return membershipHere.role() == GroupRole.MEMBER && all.size() == 1;
    }
}
