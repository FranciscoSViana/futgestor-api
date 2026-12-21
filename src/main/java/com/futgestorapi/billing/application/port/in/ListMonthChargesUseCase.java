package com.futgestorapi.billing.application.port.in;

import com.futgestorapi.billing.application.result.ChargeResult;
import com.futgestorapi.shared.domain.model.GroupId;

import java.time.YearMonth;
import java.util.List;

public interface ListMonthChargesUseCase {

    List<ChargeResult> execute(GroupId groupId, YearMonth month);
}
