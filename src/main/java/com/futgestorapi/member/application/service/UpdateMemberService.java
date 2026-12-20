package com.futgestorapi.member.application.service;

import com.futgestorapi.member.application.command.UpdateMemberCommand;
import com.futgestorapi.member.application.port.in.UpdateMemberUseCase;
import com.futgestorapi.member.application.port.out.LoadMemberPort;
import com.futgestorapi.member.application.port.out.SaveMemberPort;
import com.futgestorapi.member.application.result.MemberResult;
import com.futgestorapi.member.domain.exception.MemberNotFoundException;
import com.futgestorapi.member.domain.model.Member;
import com.futgestorapi.member.domain.model.PhoneNumber;
import com.futgestorapi.shared.tenant.ManagerAccess;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class UpdateMemberService implements UpdateMemberUseCase {

    private final LoadMemberPort loadMemberPort;
    private final SaveMemberPort saveMemberPort;
    private final ManagerAccess managerAccess;

    public UpdateMemberService(
            LoadMemberPort loadMemberPort, SaveMemberPort saveMemberPort, ManagerAccess managerAccess) {
        this.loadMemberPort = loadMemberPort;
        this.saveMemberPort = saveMemberPort;
        this.managerAccess = managerAccess;
    }

    @Override
    public MemberResult execute(UpdateMemberCommand command) {
        managerAccess.requireManager(command.requestedBy(), command.groupId());

        Member current = loadMemberPort.findByIdAndGroup(command.memberId(), command.groupId())
                .orElseThrow(MemberNotFoundException::new);
        Member updated = current.updateDetails(
                command.fullName(),
                PhoneNumber.optional(command.phone()),
                command.position(),
                command.joinedOn(),
                command.notes());
        return MemberResult.from(saveMemberPort.save(updated));
    }
}
