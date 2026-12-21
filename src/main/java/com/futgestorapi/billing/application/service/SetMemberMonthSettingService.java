package com.futgestorapi.billing.application.service;

import com.futgestorapi.billing.application.command.SetMemberMonthSettingCommand;
import com.futgestorapi.billing.application.port.in.SetMemberMonthSettingUseCase;
import com.futgestorapi.billing.application.port.out.SaveMemberMonthSettingPort;
import com.futgestorapi.billing.domain.model.MemberMonthSetting;
import com.futgestorapi.shared.domain.exception.BusinessRuleException;
import com.futgestorapi.shared.domain.model.BillableMember;
import com.futgestorapi.shared.tenant.BillableMemberLookup;
import com.futgestorapi.shared.tenant.ManagerAccess;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class SetMemberMonthSettingService implements SetMemberMonthSettingUseCase {

    private final ManagerAccess managerAccess;
    private final BillableMemberLookup memberLookup;
    private final SaveMemberMonthSettingPort saveSettingPort;

    public SetMemberMonthSettingService(
            ManagerAccess managerAccess,
            BillableMemberLookup memberLookup,
            SaveMemberMonthSettingPort saveSettingPort) {
        this.managerAccess = managerAccess;
        this.memberLookup = memberLookup;
        this.saveSettingPort = saveSettingPort;
    }

    @Override
    public void execute(SetMemberMonthSettingCommand command) {
        managerAccess.requireManager(command.requestedBy(), command.groupId());

        boolean belongsToGroup = memberLookup.findAllOf(command.groupId()).stream()
                .map(BillableMember::memberId)
                .anyMatch(command.memberId()::equals);
        if (!belongsToGroup) {
            throw new BusinessRuleException("MEMBER_NOT_IN_GROUP", "O membro informado não pertence a este grupo.");
        }

        saveSettingPort.save(command.groupId(), command.month(), new MemberMonthSetting(
                command.memberId(), command.treatment(), command.dueDay(), command.billableDays()));
    }
}
