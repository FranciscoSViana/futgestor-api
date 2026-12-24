package com.futgestorapi.billing.application.port.out;

import com.futgestorapi.billing.domain.model.Charge;
import com.futgestorapi.shared.domain.model.GroupId;

import java.time.YearMonth;
import java.util.List;
import java.util.UUID;

public interface ListChargesPort {

    List<Charge> findByGroupAndMonth(GroupId groupId, YearMonth month);

    List<Charge> findByGroupAndMember(GroupId groupId, UUID memberId);
}
