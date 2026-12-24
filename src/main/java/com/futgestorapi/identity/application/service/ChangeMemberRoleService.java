package com.futgestorapi.identity.application.service;

import com.futgestorapi.identity.application.command.ChangeMemberRoleCommand;
import com.futgestorapi.identity.application.port.in.ChangeMemberRoleUseCase;
import com.futgestorapi.identity.application.port.out.GroupManagersPort;
import com.futgestorapi.identity.application.port.out.LoadMembershipPort;
import com.futgestorapi.identity.application.port.out.SaveMembershipPort;
import com.futgestorapi.identity.application.result.MemberRoleResult;
import com.futgestorapi.identity.domain.exception.LastManagerException;
import com.futgestorapi.identity.domain.exception.MemberWithoutAccountException;
import com.futgestorapi.identity.domain.model.GroupMembership;
import com.futgestorapi.identity.domain.model.GroupRole;
import com.futgestorapi.identity.domain.model.UserId;
import com.futgestorapi.shared.tenant.ManagerAccess;
import com.futgestorapi.shared.tenant.MemberAccountLookup;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Só o gestor do grupo muda papéis, e só de quem já tem conta ativa neste grupo. O papel vale apenas para este grupo.
 * Rebaixar exige que sobre outro gestor ativo (a contagem é feita com os vínculos travados).
 */
@Service
@Transactional
public class ChangeMemberRoleService implements ChangeMemberRoleUseCase {

    private static final Logger LOG = LoggerFactory.getLogger(ChangeMemberRoleService.class);

    private final ManagerAccess managerAccess;
    private final MemberAccountLookup memberAccountLookup;
    private final LoadMembershipPort loadMembershipPort;
    private final SaveMembershipPort saveMembershipPort;
    private final GroupManagersPort groupManagersPort;

    public ChangeMemberRoleService(
            ManagerAccess managerAccess,
            MemberAccountLookup memberAccountLookup,
            LoadMembershipPort loadMembershipPort,
            SaveMembershipPort saveMembershipPort,
            GroupManagersPort groupManagersPort) {
        this.managerAccess = managerAccess;
        this.memberAccountLookup = memberAccountLookup;
        this.loadMembershipPort = loadMembershipPort;
        this.saveMembershipPort = saveMembershipPort;
        this.groupManagersPort = groupManagersPort;
    }

    @Override
    public MemberRoleResult execute(ChangeMemberRoleCommand command) {
        managerAccess.requireManager(command.requesterEmail(), command.groupId());

        UserId userId = memberAccountLookup.findLinkedUserId(command.groupId(), command.memberId())
                .map(UserId::new)
                .orElseThrow(MemberWithoutAccountException::new);
        GroupMembership membership = loadMembershipPort.find(userId, command.groupId())
                .filter(GroupMembership::active)
                .orElseThrow(MemberWithoutAccountException::new);

        if (membership.role() == command.role()) {
            return new MemberRoleResult(command.memberId(), membership.role());
        }
        if (command.role() == GroupRole.MEMBER && groupManagersPort.lockAndCountActiveManagers(command.groupId()) <= 1) {
            throw new LastManagerException();
        }

        GroupMembership saved = saveMembershipPort.save(membership.withRole(command.role()));
        LOG.info("Papel alterado: grupo={}, conta={}, papel={}", command.groupId(), userId, saved.role());
        return new MemberRoleResult(command.memberId(), saved.role());
    }
}
