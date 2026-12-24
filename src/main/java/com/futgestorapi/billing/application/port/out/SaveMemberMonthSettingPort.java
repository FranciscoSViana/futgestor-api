package com.futgestorapi.billing.application.port.out;

import com.futgestorapi.billing.domain.model.MemberMonthSetting;
import com.futgestorapi.shared.domain.model.GroupId;

import java.time.YearMonth;

public interface SaveMemberMonthSettingPort {

    /**
     * Cria ou substitui a decisão do gestor para o membro naquele mês.
     */
    MemberMonthSetting save(GroupId groupId, YearMonth month, MemberMonthSetting setting);
}
