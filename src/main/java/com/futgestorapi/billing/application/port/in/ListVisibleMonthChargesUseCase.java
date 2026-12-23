package com.futgestorapi.billing.application.port.in;

import com.futgestorapi.billing.application.result.ChargeResult;
import com.futgestorapi.shared.domain.model.GroupId;

import java.time.YearMonth;
import java.util.List;

/**
 * Cobranças do mês que a pessoa pode ver: gestor, todas; membro, só as dele.
 */
public interface ListVisibleMonthChargesUseCase {

    List<ChargeResult> execute(GroupId groupId, YearMonth month, String requestedBy);
}
