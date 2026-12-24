package com.futgestorapi.billing.application.port.out;

import com.futgestorapi.billing.domain.model.MemberMonthSetting;
import com.futgestorapi.shared.domain.model.GroupId;

import java.time.YearMonth;
import java.util.List;

public interface ListMemberMonthSettingsPort {

    List<MemberMonthSetting> findByGroupAndMonth(GroupId groupId, YearMonth month);
}
