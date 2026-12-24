package com.futgestorapi.billing.application.port.out;

import com.futgestorapi.billing.application.result.ChargeResult;
import com.futgestorapi.billing.application.result.ChargeStatusTotalResult;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public interface RenderMonthChargesPdfPort {

    byte[] render(
            YearMonth month, List<ChargeResult> charges, Map<UUID, String> memberNames,
            List<ChargeStatusTotalResult> totals, LocalDate issuedOn);
}
