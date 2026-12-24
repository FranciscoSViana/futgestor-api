package com.futgestorapi.billing.application.port.out;

import com.futgestorapi.billing.domain.model.MonthClosure;
import com.futgestorapi.shared.domain.model.GroupId;

import java.time.YearMonth;
import java.util.List;
import java.util.Optional;

public interface LoadMonthClosurePort {

    Optional<MonthClosure> find(GroupId groupId, YearMonth month);

    List<MonthClosure> findByGroup(GroupId groupId);
}
