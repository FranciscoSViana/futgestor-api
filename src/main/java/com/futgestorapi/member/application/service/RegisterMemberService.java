package com.futgestorapi.member.application.service;

import com.futgestorapi.member.application.command.RegisterMemberCommand;
import com.futgestorapi.member.application.port.in.RegisterMemberUseCase;
import com.futgestorapi.member.application.port.out.SaveMemberPort;
import com.futgestorapi.member.application.result.MemberResult;
import com.futgestorapi.member.domain.model.Member;
import com.futgestorapi.member.domain.model.PhoneNumber;
import com.futgestorapi.shared.tenant.ManagerAccess;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;

@Service
@Transactional
public class RegisterMemberService implements RegisterMemberUseCase {

    private final SaveMemberPort saveMemberPort;
    private final Clock clock;
    private final ManagerAccess managerAccess;

    public RegisterMemberService(SaveMemberPort saveMemberPort, Clock clock, ManagerAccess managerAccess) {
        this.saveMemberPort = saveMemberPort;
        this.clock = clock;
        this.managerAccess = managerAccess;
    }

    @Override
    public MemberResult execute(RegisterMemberCommand command) {
        managerAccess.requireManager(command.requestedBy(), command.groupId());

        LocalDate joinedOn = command.joinedOn() != null ? command.joinedOn() : LocalDate.now(clock);
        Member member = Member.register(
                command.groupId(),
                command.fullName(),
                PhoneNumber.optional(command.phone()),
                command.position(),
                joinedOn,
                command.notes());
        return MemberResult.from(saveMemberPort.save(member));
    }
}
