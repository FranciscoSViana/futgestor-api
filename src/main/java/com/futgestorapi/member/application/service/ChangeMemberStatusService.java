package com.futgestorapi.member.application.service;

import com.futgestorapi.member.application.command.ChangeMemberStatusCommand;
import com.futgestorapi.member.application.port.in.ChangeMemberStatusUseCase;
import com.futgestorapi.member.application.port.out.LoadMemberPort;
import com.futgestorapi.member.application.port.out.SaveMemberPort;
import com.futgestorapi.member.application.result.MemberResult;
import com.futgestorapi.member.domain.exception.MemberNotFoundException;
import com.futgestorapi.member.domain.model.Member;
import com.futgestorapi.shared.tenant.ManagerAccess;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class ChangeMemberStatusService implements ChangeMemberStatusUseCase {

    private final LoadMemberPort loadMemberPort;
    private final SaveMemberPort saveMemberPort;
    private final ManagerAccess managerAccess;

    public ChangeMemberStatusService(
            LoadMemberPort loadMemberPort, SaveMemberPort saveMemberPort, ManagerAccess managerAccess) {
        this.loadMemberPort = loadMemberPort;
        this.saveMemberPort = saveMemberPort;
        this.managerAccess = managerAccess;
    }

    @Override
    public MemberResult execute(ChangeMemberStatusCommand command) {
        managerAccess.requireManager(command.requestedBy(), command.groupId());

        Member current = loadMemberPort.findByIdAndGroup(command.memberId(), command.groupId())
                .orElseThrow(MemberNotFoundException::new);
        Member changed = command.action().applyTo(current);
        return MemberResult.from(saveMemberPort.save(changed));
    }
}
